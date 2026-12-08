package com.campus.framework.aop;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.reservation.dto.BookingOutcome;
import com.campus.modules.reservation.dto.ReceiptView;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.*;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeaderAopTest {
    private static final Actor ACTOR = new Actor("student-1", "student", "verified-session", List.of(new Scope("SELF", "student-1")), Set.of("reservation:create"));
    private static final BookingOutcome.Success SUCCESS = new BookingOutcome.Success(new ReceiptView("booking-1", "room-1", LocalDate.of(2026, 11, 30), 600, 60, 2, true, "小组讨论", "confirmed", "student-1", 1L, null, null, List.of()));

    private JdbcTemplate jdbc;
    private TransactionTemplate tx;
    private ActorAccess actors;
    private ObjectMapper json;
    private IdempotentAspect idem;

    @SuppressWarnings("unchecked")
    @BeforeEach void setup() {
        var data = new DriverManagerDataSource("jdbc:h2:mem:aop_" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        jdbc = new JdbcTemplate(data);
        jdbc.execute("CREATE TABLE sys_account (id VARCHAR(64) PRIMARY KEY)");
        jdbc.update("INSERT INTO sys_account(id) VALUES (?)", ACTOR.accountId());
        new ResourceDatabasePopulator(new ClassPathResource("sql/modules/common/schema.sql")).execute(data);
        jdbc.execute("CREATE TABLE writes (id VARCHAR(64) PRIMARY KEY)");
        tx = new TransactionTemplate(new DataSourceTransactionManager(data));
        ObjectProvider<AuthContext> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(() -> ACTOR);
        actors = new ActorAccess(provider);
        json = new ObjectMapper().findAndRegisterModules();
        idem = new IdempotentAspect(actors, jdbc, json);
        var request = new MockHttpServletRequest();
        request.addHeader("Idempotency-Key", "stable-key");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach void cleanup() {
        RequestContextHolder.resetRequestAttributes();
        DataScopeContext.set(null);
    }

    @Test void exactScopeAndWildcardAreFailClosed() {
        assertTrue(DataScopeContext.allows(ACTOR, "SELF", "student-1"));
        assertFalse(DataScopeContext.allows(ACTOR, "SELF", "student-2"));
        assertFalse(DataScopeContext.allows(ACTOR, "ALL", "*"));
        var campus = new Actor("admin-1", "admin", "s", List.of(new Scope("ALL", "*")), Set.of());
        assertTrue(DataScopeContext.allows(campus, "ALL", "*"));
        assertTrue(DataScopeContext.allows(campus, "SPACE", "room-1"));
        assertFalse(DataScopeContext.allows(campus, "SPACE", "*"));
        assertFalse(DataScopeContext.allows(campus, "BOGUS", "room-1"));
        assertFalse(DataScopeContext.allows(null, "SELF", "student-1"));
    }

    @Test void scopeContextRestoredEvenOnFailure() throws Throwable {
        var scope = new DataScopeAspect(actors);
        DataScope annotation = Fixture.class.getDeclaredMethod("scoped").getAnnotation(DataScope.class);
        ProceedingJoinPoint point = mock(ProceedingJoinPoint.class);
        when(point.proceed()).thenAnswer(invocation -> {
            assertEquals(ACTOR, DataScopeContext.require());
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
        });
        assertThrows(BizException.class, () -> scope.bind(point, annotation));
        assertNull(DataScopeContext.current());
    }

    @Test void hashStableAcrossScopeOrderAndSessionRefreshButBindsGrantsAndPayload() {
        var first = new Actor("a", "student", "s1", List.of(new Scope("SELF", "a"), new Scope("CLASS", "c")), Set.of("read", "write"));
        var second = new Actor("a", "student", "s2", List.of(new Scope("CLASS", "c"), new Scope("SELF", "a")), Set.of("write", "read"));
        var changed = new Actor("a", "student", "s2", List.of(new Scope("CLASS", "c")), Set.of("write", "read"));
        String hash = idem.requestHash(first, "service", new Object[]{Map.of("b", 2, "a", 1), first});
        assertEquals(hash, idem.requestHash(second, "service", new Object[]{Map.of("a", 1, "b", 2), second}));
        assertNotEquals(hash, idem.requestHash(changed, "service", new Object[]{Map.of("a", 1, "b", 2), changed}));
        assertNotEquals(hash, idem.requestHash(first, "service", new Object[]{Map.of("a", 2, "b", 2), first}));
    }

    @Test void explicitlyDecodesSealedBookingOutcomeAndNestedResponse() throws Exception {
        assertEquals(SUCCESS, idem.deserialize(json.writeValueAsString(SUCCESS), BookingOutcome.class));
        var conflict = new BookingOutcome.Conflict(600, 660, List.of());
        assertEquals(conflict, idem.deserialize(json.writeValueAsString(conflict), BookingOutcome.class));
        Method wrapped = Fixture.class.getDeclaredMethod("wrapped");
        var result = Result.ok(SUCCESS);
        assertEquals(result, idem.deserialize(json.writeValueAsString(result), wrapped.getGenericReturnType()));
        assertThrows(Exception.class, () -> idem.deserialize("{\"kind\":\"other\"}", BookingOutcome.class));
    }

    @Test void sameRequestReturnsStoredTypedResultAndDifferentPayloadConflicts() throws Exception {
        AtomicInteger executions = new AtomicInteger();
        ProceedingJoinPoint original = writePoint("payload", executions, false);
        assertEquals(SUCCESS, execute(original));
        ProceedingJoinPoint retry = writePoint("payload", executions, false);
        assertEquals(SUCCESS, execute(retry));
        assertEquals(1, executions.get());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM writes", Integer.class));
        assertEquals("SUCCEEDED", jdbc.queryForObject("SELECT status FROM sys_idempotency_record", String.class));
        var mismatch = assertThrows(BizException.class, () -> execute(writePoint("different", executions, false)));
        assertEquals(ErrorCode.IDEMPOTENCY_PAYLOAD_MISMATCH, mismatch.code());
        assertEquals(1, executions.get());
    }

    @Test void failedWriteAndClaimRollbackTogetherAndRetryCanSucceed() throws Exception {
        AtomicInteger executions = new AtomicInteger();
        assertThrows(BizException.class, () -> execute(writePoint("payload", executions, true)));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM writes", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM sys_idempotency_record", Integer.class));
        assertEquals(SUCCESS, execute(writePoint("payload", executions, false)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM sys_idempotency_record", Integer.class));
    }

    @Test void concurrentSameKeySubmissionsCommitOneWrite() throws Exception {
        AtomicInteger executions = new AtomicInteger();
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        var first = writePoint("payload", executions, false);
        var second = writePoint("payload", executions, false);
        try {
            doAnswer(invocation -> {
                firstStarted.countDown();
                assertTrue(releaseFirst.await(5, TimeUnit.SECONDS));
                executions.incrementAndGet();
                jdbc.update("INSERT INTO writes(id) VALUES (?)", "booking-1");
                return SUCCESS;
            }).when(first).proceed();
        } catch (Throwable e) { throw new AssertionError(e); }
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Object> result1 = workers.submit(() -> executeInRequest(first));
            assertTrue(firstStarted.await(5, TimeUnit.SECONDS));
            Future<Object> result2 = workers.submit(() -> executeInRequest(second));
            releaseFirst.countDown();
            assertEquals(SUCCESS, result1.get(8, TimeUnit.SECONDS));
            assertEquals(SUCCESS, result2.get(8, TimeUnit.SECONDS));
            assertEquals(1, executions.get());
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM writes", Integer.class));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM sys_idempotency_record", Integer.class));
        } finally { releaseFirst.countDown(); workers.shutdownNow(); }
    }

    @Test void independentAuditRecordsActualTransactionCompletion() throws Throwable {
        List<String> outcomes = new ArrayList<>();
        AuditWriter writer = new AuditWriter(jdbc) {
            @Override public void independent(Actor actor,String module,String action,String bizId,String outcome,long elapsed) { outcomes.add(outcome); }
        };
        var audit = new AuditLogAspect(actors, writer);
        var annotation = Fixture.class.getDeclaredMethod("audited").getAnnotation(AuditLog.class);
        ProceedingJoinPoint point = mock(ProceedingJoinPoint.class);
        when(point.getArgs()).thenReturn(new Object[]{});
        when(point.proceed()).thenReturn("finished");
        tx.execute(status -> {
            try { assertEquals("finished", audit.audit(point, annotation)); }
            catch (Throwable e) { throw new AssertionError(e); }
            assertTrue(outcomes.isEmpty());
            status.setRollbackOnly();
            return null;
        });
        assertEquals(List.of("FAILED"), outcomes);
        tx.execute(status -> {
            try { audit.audit(point, annotation); }
            catch (Throwable e) { throw new AssertionError(e); }
            assertEquals(List.of("FAILED"), outcomes);
            return null;
        });
        assertEquals(List.of("FAILED", "SUCCESS"), outcomes);
    }

    private Object executeInRequest(ProceedingJoinPoint point) {
        var request = new MockHttpServletRequest();
        request.addHeader("Idempotency-Key", "stable-key");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        try { return execute(point); }
        finally { RequestContextHolder.resetRequestAttributes(); }
    }

    @Test void auditMetadataDoesNotSerializeArguments() {
        assertNull(AuditLogAspect.safeBusinessId(new Object[]{Map.of("privateText", "secret")}, 0));
        assertNull(AuditLogAspect.safeBusinessId(new Object[]{"含业务正文"}, 0));
        assertNull(AuditLogAspect.safeBusinessId(new Object[]{"not opted in"}, -1));
        assertEquals("notice-1", AuditLogAspect.safeBusinessId(new Object[]{"notice-1"}, 0));
    }

    private Object execute(ProceedingJoinPoint point) {
        var annotation = Fixture.method().getAnnotation(Idempotent.class);
        return tx.execute(status -> {
            try { return idem.once(point, annotation); }
            catch (RuntimeException | Error e) { throw e; }
            catch (Throwable e) { throw new AssertionError(e); }
        });
    }
    private ProceedingJoinPoint writePoint(String payload, AtomicInteger executions, boolean fail) throws Exception {
        var point = mock(ProceedingJoinPoint.class);
        var signature = mock(MethodSignature.class);
        when(point.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(Fixture.method());
        when(signature.toLongString()).thenReturn("Fixture.write(String)");
        when(point.getArgs()).thenReturn(new Object[]{payload});
        try {
            when(point.proceed()).thenAnswer(invocation -> {
                executions.incrementAndGet();
                jdbc.update("INSERT INTO writes(id) VALUES (?)", "booking-1");
                if (fail) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
                return SUCCESS;
            });
        } catch (Throwable e) { throw new AssertionError(e); }
        return point;
    }
    static final class Fixture {
        @Idempotent(value="reservation-create", permission="reservation:create") public BookingOutcome write(String payload) { return null; }
        @DataScope(permission="reservation:create") public void scoped() {}
        @AuditLog(module="test", action="write", independent=true) public void audited() {}
        public Result<BookingOutcome> wrapped() { return null; }
        static Method method() { try { return Fixture.class.getDeclaredMethod("write", String.class); } catch (Exception e) { throw new AssertionError(e); } }
    }
}

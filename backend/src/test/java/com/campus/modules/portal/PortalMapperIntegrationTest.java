package com.campus.modules.portal;

import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.portal.mapper.PortalMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.jdbc.ScriptRunner;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Real MyBatis XML + actual H2 MySQL-mode queries; no Spring Boot/network dependency for this test. */
class PortalMapperIntegrationTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 10, 0);
    private static final Actor ADMIN = new Actor("admin-test", "admin", "session-admin", List.of(new Scope("ALL", "*")), Set.of());
    private static final Actor STUDENT = new Actor("student-test", "student", "session-student", List.of(new Scope("SELF", "student-test"),new Scope("CLASS", "class-test")), Set.of());
    private static final Actor OTHER = new Actor("other-test", "student", "session-other", List.of(new Scope("SELF", "other-test")), Set.of());
    private static final Actor TEACHER = new Actor("teacher-test", "teacher", "session-teacher", List.of(new Scope("CLASS", "class-test")), Set.of());
    private static final Actor COUNSELOR = new Actor("counselor-test", "counselor", "session-counselor", List.of(new Scope("CLASS", "class-test")), Set.of());

    @Test void noticeMappingScopeStateAndReadReceipt() throws Exception {
        try(var session = setup().openSession(false)) {
            PortalMapper m = session.getMapper(PortalMapper.class);
            m.createNotice("notice-1", "公开公告", "公开正文", "*", "ALL", "*", ADMIN.accountId());
            m.createNotice("notice-2", "班级公告", "班级正文", ",student,", "CLASS", "class-test", ADMIN.accountId());
            m.createNotice("notice-3", "教师公告", "教师正文", ",teacher,", "CLASS", "class-test", ADMIN.accountId());
            m.createNotice("notice-4", "未发布公告", "草稿正文", "*", "ALL", "*", ADMIN.accountId());
            for (String id : List.of("notice-1", "notice-2", "notice-3")) assertEquals(1,m.noticeStatus(id,"DRAFT","PUBLISHED",ADMIN.accountId()));
            assertEquals(4,m.countNotices(ADMIN,true,null));
            assertEquals(2,m.countNotices(STUDENT,false,null));
            assertEquals(1,m.countNotices(OTHER,false,null));
            assertEquals(0,m.countNotices(STUDENT,false,"未发布"));
            assertEquals(1,m.notices(STUDENT,false,"班级",0,20).size());
            assertNull(m.notice(OTHER,false,"notice-2"));
            assertNull(m.notice(STUDENT,false,"notice-3"));
            assertNotNull(m.notice(TEACHER,false,"notice-3"));
            var open=m.notice(STUDENT,false,"notice-2");
            assertEquals("CLASS",open.scopeType());assertEquals("class-test",open.scopeId());
            assertEquals("班级正文",open.body());assertFalse(open.read());assertNotNull(open.publishedAt());
            assertEquals(1,m.readNotice("read-1","notice-2",STUDENT.accountId()));
            assertTrue(m.notice(STUDENT,false,"notice-2").read());
            assertFalse(m.notice(ADMIN,true,"notice-2").read());
            assertEquals(1,m.noticeStatus("notice-2","PUBLISHED","WITHDRAWN",ADMIN.accountId()));
            assertNull(m.notice(STUDENT,false,"notice-2"));
            assertEquals("WITHDRAWN",m.notice(ADMIN,true,"notice-2").status());
            m.createNotice("notice-own", "辅导员草稿", "本人创建", ",student,", "CLASS", "class-test", COUNSELOR.accountId());
            m.createNotice("notice-scope-mismatch", "其他班草稿", "不可见", ",student,", "CLASS", "another-class", COUNSELOR.accountId());
            assertEquals(1,m.countNotices(COUNSELOR,true,null));
            assertEquals("notice-own",m.notices(COUNSELOR,true,null,0,20).get(0).id());
            assertNull(m.notice(COUNSELOR,true,"notice-2"));assertNull(m.notice(COUNSELOR,true,"notice-scope-mismatch"));
            session.commit();
        }
    }

    @Test void guideMappingAndEffectivityEnforceAudienceBeforeSearch() throws Exception {
        SqlSessionFactory factory=setup();
        try(var session = factory.openSession(false)) {
            PortalMapper m=session.getMapper(PortalMapper.class);
            m.createGuide("guide-1", "policy-1", "教室预约", ADMIN.accountId());
            m.createVersion("version-1","guide-1",1,"当前预约时长一小时",",student,","CLASS","class-test",NOW.minusDays(1),NOW.plusDays(1),ADMIN.accountId());
            m.createVersion("version-2","guide-1",2,"未来预约制度",",student,","CLASS","class-test",NOW.plusDays(1),NOW.plusDays(2),ADMIN.accountId());
            m.createVersion("version-3","guide-1",3,"历史预约制度",",student,","CLASS","class-test",NOW.minusDays(3),NOW.minusDays(2),ADMIN.accountId());
            m.createVersion("version-4","guide-1",4,"尚未发布制度","*","ALL","*",null,null,ADMIN.accountId());
            for(String id: List.of("version-1","version-2","version-3"))assertEquals(1,m.guideStatus(id,"DRAFT","PUBLISHED",ADMIN.accountId()));
            assertEquals(4,m.latestVersion("guide-1"));
            assertEquals("guide-1",m.lockGuide("guide-1"));
            assertEquals(4,m.countGuides(ADMIN,true,null,NOW));
            assertEquals(1,m.countGuides(STUDENT,false,"预约",NOW));
            assertEquals(0,m.countGuides(OTHER,false,"预约",NOW));
            assertEquals(0,m.countGuides(TEACHER,false,"预约",NOW));
            assertNull(m.guide(STUDENT,false,"version-2",NOW));
            assertNull(m.guide(STUDENT,false,"version-3",NOW));
            assertNull(m.guide(STUDENT,false,"version-4",NOW));
            var current=m.guide(STUDENT,false,"guide-1",NOW);
            assertEquals("version-1",current.versionId());assertEquals(1,current.versionNo());
            assertEquals("教室预约",current.title());assertEquals("当前预约时长一小时",current.content());
            assertEquals(NOW.minusDays(1),current.effectiveFrom());assertEquals(NOW.plusDays(1),current.effectiveTo());
            assertEquals(1,m.guides(STUDENT,false,"预约",NOW,0,1).size());
            assertTrue(m.guides(STUDENT,false,"预约",NOW,1,1).isEmpty());
            assertEquals(1,m.guideStatus("version-1","PUBLISHED","WITHDRAWN",ADMIN.accountId()));
            assertNull(m.guide(STUDENT,false,"guide-1",NOW));
            session.rollback();
        }
        // A fresh SQL session proves those uncommitted writes were rolled back, not just cached.
        try(var session=factory.openSession()){
            assertNull(session.getMapper(PortalMapper.class).guide(ADMIN,true,"guide-1",NOW));
        }
    }

    private static SqlSessionFactory setup() throws Exception {
        JdbcDataSource source=new JdbcDataSource();
        source.setURL("jdbc:h2:mem:portal-"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");
        source.setUser("sa");source.setPassword("");
        try(Connection c=source.getConnection()) {
            ScriptRunner runner=new ScriptRunner(c);runner.setStopOnError(true);runner.setLogWriter(null);runner.setErrorLogWriter(null);
            try(var reader=Resources.getResourceAsReader("sql/modules/identity/schema.sql")){runner.runScript(reader);}
            try(var reader=Resources.getResourceAsReader("sql/modules/portal/schema.sql")){runner.runScript(reader);}
            try(var ps=c.prepareStatement("INSERT INTO sys_account(id,account_no,display_name) VALUES(?,?,?)")){
                for(Actor actor:List.of(ADMIN,STUDENT,OTHER,TEACHER,COUNSELOR)){
                    ps.setString(1,actor.accountId());ps.setString(2,actor.accountId());ps.setString(3,"测试账号");ps.addBatch();
                }ps.executeBatch();
            }
            c.commit();
        }
        Configuration configuration=new Configuration(new Environment("portal-test",new JdbcTransactionFactory(),source));
        configuration.setMapUnderscoreToCamelCase(true);
        try(var xml=Resources.getResourceAsStream("mapper/portal/PortalMapper.xml")){
            new XMLMapperBuilder(xml,configuration,"mapper/portal/PortalMapper.xml",configuration.getSqlFragments()).parse();
        }
        return new SqlSessionFactoryBuilder().build(configuration);
    }
}

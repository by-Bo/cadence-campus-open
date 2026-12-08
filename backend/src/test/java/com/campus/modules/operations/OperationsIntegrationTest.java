package com.campus.modules.operations;
import com.campus.common.api.PageQuery;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.*;
import com.campus.framework.storage.StorageService;
import com.campus.modules.repair.service.impl.RepairService;
import com.campus.modules.repair.model.RepairModels.*;
import com.campus.modules.lostfound.service.impl.LostFoundService;
import com.campus.modules.lostfound.model.LostFoundModels;
import com.campus.modules.notify.service.impl.NotificationService;
import com.campus.modules.notify.service.NotificationOutboxService.Event;
import com.campus.modules.ai.welcome.WelcomeChatService;
import com.campus.modules.academic.exam.ExamService;
import com.campus.modules.academic.exam.ExamModels;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayInputStream;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
@ActiveProfiles("test")
class OperationsIntegrationTest {
 @Autowired ExamService exams;@Autowired RepairService repair;@Autowired LostFoundService lost;@Autowired NotificationService notify;@Autowired JdbcTemplate jdbc;@Autowired StorageService storage;@Autowired PlatformTransactionManager tm;
 Actor student=actor("student-01","student","SELF","student-01"),other=actor("student-02","student","SELF","student-02"),tech=actor("technician-01","technician","BUILDING","T3"),manager=actor("logistics-01","logistics","BUILDING","T3"),wrong=actor("logistics-01","logistics","BUILDING","T4"),admin=actor("admin-01","admin","ALL","*");
 static Actor actor(String id,String role,String type,String scope){return new Actor(id,role,"test",List.of(new Scope(type,scope)),Set.of());}
 @Test @Transactional void repairLifecycleOwnershipScopeAndOutbox(){
  jdbc.update("UPDATE sys_account SET enabled=TRUE WHERE id='technician-01'");
  View r=repair.create(new Create("T3-101","OTHER","灯具损坏"),student);String id=r.id();
  assertEquals("SUBMITTED",r.status());assertThrows(BizException.class,()->repair.detail(id,other));assertThrows(BizException.class,()->repair.dispatch(id,new Dispatch(tech.accountId(),"维修"),wrong));
  assertEquals(1,repair.mine(PageQuery.defaults(),null,student).items().stream().filter(x->x.id().equals(id)).count());
  assertEquals("DISPATCHED",repair.dispatch(id,new Dispatch(tech.accountId(),"维修"),manager).status());
  assertEquals("PROCESSING",repair.accept(id,tech).status());assertThrows(BizException.class,()->repair.accept(id,tech));
  assertEquals("FINISHED",repair.finish(id,new Note("已修复"),tech).status());assertEquals("CONFIRMED",repair.confirm(id,student).status());
  assertEquals("REPAIR",repair.reopen(id,new Note("仍有故障"),student).status());
  assertEquals(6,repair.detail(id,student).actions().size());
  assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM notify_outbox WHERE biz_id=?",Integer.class,id)>=6);
 }
 @Test @Transactional void repairRuleAndAttachmentAccess(){
  jdbc.update("UPDATE sys_account SET enabled=TRUE WHERE id='technician-01'");
  repair.saveRule(new RuleInput("T3-101",tech.accountId(),"WATER",true),manager);
  View r=repair.create(new Create("T3-101","WATER","漏水"),student);
  assertEquals("DISPATCHED",r.status());
  byte[] bytes={1,2,3};var file=storage.store("REPAIR",r.id(),"test.png","image/png",bytes.length,new ByteArrayInputStream(bytes),student);
  assertEquals(file.fileId(),storage.list("REPAIR",r.id(),tech).get(0).fileId());
  assertThrows(BizException.class,()->storage.readMetadata(file.fileId(),other));
  assertThrows(BizException.class,()->storage.store("REPAIR",r.id(),"x.png","image/png",bytes.length,new ByteArrayInputStream(bytes),other));
 }
 @Test @Transactional void lostFoundPrivacyReviewAndTwoPartyConfirmation(){
  var v=lost.create(new LostFoundModels.Create("T3-101","FOUND","钥匙","校园拾获"),student);String id=v.post().id();
  assertThrows(BizException.class,()->lost.detail(id,other));assertThrows(BizException.class,()->lost.review(id,new LostFoundModels.Decision(true),wrong));
  assertEquals("APPROVED",lost.review(id,new LostFoundModels.Decision(true),admin).post().status());
  assertTrue(lost.posts(PageQuery.defaults(),false,null,other).items().stream().anyMatch(x->x.id().equals(id)));
  var claim=lost.claim(id,new LostFoundModels.ClaimInput("私密核验线索"),other).claims().get(0);String cid=claim.id();
  assertNull(claim.verificationNote());assertEquals("私密核验线索",lost.detail(id,student).claims().get(0).verificationNote());
  lost.claim(id,new LostFoundModels.ClaimInput("其他待核验线索"),actor("teacher-01","teacher","SELF","teacher-01"));
  assertThrows(BizException.class,()->lost.claim(id,new LostFoundModels.ClaimInput("重复"),other));
  assertEquals("APPROVED",lost.decide(id,cid,new LostFoundModels.Decision(true),student).claims().stream().filter(x->x.id().equals(cid)).findFirst().orElseThrow().status());
  assertEquals("HANDED_OVER",lost.handover(id,cid,student).claims().stream().filter(x->x.id().equals(cid)).findFirst().orElseThrow().status());
  assertEquals("PUBLISHER_CONFIRMED",lost.confirm(id,cid,student).claims().stream().filter(x->x.id().equals(cid)).findFirst().orElseThrow().status());
  assertThrows(BizException.class,()->lost.confirm(id,cid,student));
  var end=lost.confirm(id,cid,other);assertEquals("CLOSED",end.post().status());assertEquals("RETURNED",end.claims().get(0).status());assertTrue(lost.detail(id,student).claims().stream().allMatch(c->c.verificationNote()==null));
 }
 @Test void outboxDedupAndIdempotentDeliveryAndRollback(){
  String key=UUID.randomUUID().toString();Event e=new Event(key,"REPAIR",key,student.accountId(),"IN_APP","TEST",Map.of("title","测试通知","body","测试内容"),"/p/M20?id="+key);
  new TransactionTemplate(tm).executeWithoutResult(tx->{notify.append(e);tx.setRollbackOnly();});
  assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM notify_outbox WHERE event_id=?",Integer.class,key));
  notify.append(e);notify.append(e);
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM notify_outbox WHERE event_id=?",Integer.class,key));
  String outbox=jdbc.queryForObject("SELECT id FROM notify_outbox WHERE event_id=?",String.class,key);
  try{notify.deliverOne(outbox);notify.deliverOne(outbox);String msg=jdbc.queryForObject("SELECT id FROM notify_message WHERE outbox_id=?",String.class,outbox);
   assertEquals("测试通知",notify.detail(msg,student).title());assertThrows(BizException.class,()->notify.detail(msg,other));notify.markRead(msg,student);assertNotNull(notify.detail(msg,student).readAt());
  }finally{jdbc.update("DELETE FROM notify_message WHERE outbox_id=?",outbox);jdbc.update("DELETE FROM notify_outbox WHERE id=?",outbox);}
 }
 @Test @Transactional void examVisibilityAndSharedOccupancy(){
  String suffix=UUID.randomUUID().toString().substring(0,8),sem="sem-"+suffix,course="c-"+suffix,cls="t-"+suffix;
  jdbc.update("INSERT INTO acad_semester(id,semester_code,name,start_date,end_date) VALUES(?,?,?,'2026-11-01','2026-12-31')",sem,sem,"测试学期");
  jdbc.update("INSERT INTO acad_course(id,course_code,name,credits) VALUES(?,?,?,3)",course,course,"测试课程");
  jdbc.update("INSERT INTO acad_teaching_class(id,semester_id,course_id,teacher_id,class_code,capacity) VALUES(?,?,?,'teacher-01',?,10)",cls,sem,course,cls);
  jdbc.update("INSERT INTO acad_enrollment(id,teaching_class_id,student_id) VALUES(?,?,'student-01')","en-"+suffix,cls);
  Actor academic=new Actor("admin-01","admin","exam",List.of(new Scope("ALL","*")),Set.of("academic:manage"));
  var start=LocalDateTime.of(2026,12,15,9,0);var input=new ExamModels.Input(cls,"T3-101",start,start.plusHours(1));
  var e=exams.create(input,academic);assertEquals("PUBLISHED",e.status());
  assertEquals(12,jdbc.queryForObject("SELECT COUNT(*) FROM res_occupied_slot WHERE source_type='EXAM' AND source_id=?",Integer.class,e.id()));
  assertEquals(1,exams.list(student,PageQuery.defaults(),sem,false).total());assertEquals(0,exams.list(other,PageQuery.defaults(),sem,false).total());
  assertThrows(BizException.class,()->exams.create(input,student));assertThrows(BizException.class,()->exams.create(input,academic));
  assertEquals("CANCELLED",exams.cancel(e.id(),academic).status());assertEquals(0,exams.list(student,PageQuery.defaults(),sem,false).total());
  assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM res_occupied_slot WHERE source_type='EXAM' AND source_id=?",Integer.class,e.id()));
 }
 @Test void welcomeLocalFallbackDoesNotRequireCredentials(){var s=new WelcomeChatService(new ObjectMapper(),"","deepseek-flash");assertEquals("LOCAL",s.answer(WelcomeChatService.Topic.DEMO).mode());assertTrue(s.answer(WelcomeChatService.Topic.DEMO).text().contains("演示账号"));}
}

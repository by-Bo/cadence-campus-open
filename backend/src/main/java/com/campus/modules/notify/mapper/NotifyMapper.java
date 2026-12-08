package com.campus.modules.notify.mapper;
import com.campus.modules.notify.model.NotifyModels.*;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface NotifyMapper {
    String OUTBOX="id,event_id,recipient_id,channel,biz_type,biz_id,payload_json,status,attempts,next_attempt_at,last_error,created_at";
    String MSG="id,outbox_id,recipient_id,title,body,target_path,read_at,created_at";
    String TPL="id,template_code,title_template,body_template,enabled";
    @Insert(""" 
      INSERT INTO notify_outbox(id,event_id,recipient_id,channel,biz_type,biz_id,payload_json,status,attempts,created_by,updated_by)
      VALUES(#{id},#{eventId},#{recipientId},#{channel},#{bizType},#{bizId},#{payloadJson},'PENDING',0,#{recipientId},#{recipientId})
      """) int insert(Outbox row);
    @Select("SELECT COUNT(*) FROM notify_outbox WHERE event_id=#{eventId} AND recipient_id=#{recipientId} AND channel=#{channel}") int existsEvent(@Param("eventId") String eventId,@Param("recipientId") String recipientId,@Param("channel") String channel);
    @Select("SELECT id FROM notify_outbox WHERE status='PENDING' AND (next_attempt_at IS NULL OR next_attempt_at <= #{now}) ORDER BY created_at,id LIMIT #{limit}") List<String> due(@Param("now") LocalDateTime now,@Param("limit") int limit);
    @Select("SELECT "+OUTBOX+" FROM notify_outbox WHERE id=#{id} FOR UPDATE") Outbox lock(String id);
    @Update("UPDATE notify_outbox SET status='DELIVERED',claimed_until=NULL,last_error=NULL,next_attempt_at=NULL,updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND status='PENDING'") int delivered(String id);
    @Update("UPDATE notify_outbox SET attempts=#{attempts},status=#{status},next_attempt_at=#{next},last_error=#{error},claimed_until=NULL,updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND status='PENDING'") int failed(@Param("id") String id,@Param("attempts") int attempts,@Param("status") String status,@Param("next") LocalDateTime next,@Param("error") String error);
    @Update("UPDATE notify_outbox SET status='PENDING',attempts=0,next_attempt_at=NULL,last_error=NULL,claimed_until=NULL,updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND status='FAILED'") int retry(String id);
    @Select("SELECT COUNT(*) FROM notify_message WHERE outbox_id=#{id}") int messageExists(String id);
    @Insert("INSERT INTO notify_message(id,outbox_id,recipient_id,title,body,target_path,created_by,updated_by) VALUES(#{id},#{outboxId},#{recipientId},#{title},#{body},#{targetPath},#{recipientId},#{recipientId})") int insertMessage(Message row);
    @Select("SELECT "+MSG+" FROM notify_message WHERE recipient_id=#{recipient} ORDER BY created_at DESC,id LIMIT #{limit} OFFSET #{offset}") List<Message> messages(@Param("recipient") String recipient,@Param("offset") long offset,@Param("limit") int limit);
    @Select("SELECT COUNT(*) FROM notify_message WHERE recipient_id=#{recipient}") long messageCount(String recipient);
    @Select("SELECT "+MSG+" FROM notify_message WHERE id=#{id} AND recipient_id=#{recipient}") Message message(@Param("id") String id,@Param("recipient") String recipient);
    @Update("UPDATE notify_message SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP(3)),updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND recipient_id=#{recipient}") int markRead(@Param("id") String id,@Param("recipient") String recipient);
    @Select("SELECT "+TPL+" FROM notify_template WHERE template_code=#{code}") Template template(String code);
    @Select("SELECT "+TPL+" FROM notify_template ORDER BY template_code") List<Template> templates();
    @Insert("INSERT INTO notify_template(id,template_code,title_template,body_template,enabled,created_by,updated_by) VALUES(#{r.id},#{r.templateCode},#{r.titleTemplate},#{r.bodyTemplate},#{r.enabled},#{actor},#{actor})") int insertTemplate(@Param("r") Template row,@Param("actor") String actor);
    @Update("UPDATE notify_template SET title_template=#{r.titleTemplate},body_template=#{r.bodyTemplate},enabled=#{r.enabled},updated_by=#{actor},updated_at=CURRENT_TIMESTAMP(3) WHERE template_code=#{r.templateCode}") int updateTemplate(@Param("r") Template row,@Param("actor") String actor);
    @Select("<script>SELECT "+OUTBOX+" FROM notify_outbox <where><if test='status != null and status != &quot;&quot;'>status=#{status}</if></where> ORDER BY created_at DESC,id LIMIT #{limit} OFFSET #{offset}</script>") List<Outbox> deliveries(@Param("status") String status,@Param("offset") long offset,@Param("limit") int limit);
    @Select("<script>SELECT COUNT(*) FROM notify_outbox <where><if test='status != null and status != &quot;&quot;'>status=#{status}</if></where></script>") long deliveryCount(String status);
}

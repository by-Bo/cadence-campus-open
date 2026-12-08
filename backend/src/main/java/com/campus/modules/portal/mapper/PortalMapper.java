package com.campus.modules.portal.mapper;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.portal.dto.PortalModels.*;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.*;
@Mapper
public interface PortalMapper {
    List<NoticeView> notices(@Param("actor") Actor actor,@Param("admin") boolean admin,@Param("q") String query,@Param("offset") long offset,@Param("size") int size);
    long countNotices(@Param("actor") Actor actor,@Param("admin") boolean admin,@Param("q") String query);
    NoticeView notice(@Param("actor") Actor actor,@Param("admin") boolean admin,@Param("id") String id);
    List<GuideView> guides(@Param("actor") Actor actor,@Param("admin") boolean admin,@Param("q") String query,@Param("now") LocalDateTime now,@Param("offset") long offset,@Param("size") int size);
    long countGuides(@Param("actor") Actor actor,@Param("admin") boolean admin,@Param("q") String query,@Param("now") LocalDateTime now);
    GuideView guide(@Param("actor") Actor actor,@Param("admin") boolean admin,@Param("id") String id,@Param("now") LocalDateTime now);
    @Insert("INSERT INTO portal_notice(id,title,body,visible_roles,scope_type,scope_id,status,created_by,updated_by) VALUES(#{id},#{title},#{body},#{roles},#{scopeType},#{scopeId},'DRAFT',#{actorId},#{actorId})")
    int createNotice(@Param("id") String id,@Param("title") String title,@Param("body") String body,@Param("roles") String roles,@Param("scopeType") String scopeType,@Param("scopeId") String scopeId,@Param("actorId") String actorId);
    @Update("UPDATE portal_notice SET title=#{title},body=#{body},visible_roles=#{roles},scope_type=#{scopeType},scope_id=#{scopeId},updated_by=#{actorId},updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND status='DRAFT'")
    int updateNotice(@Param("id") String id,@Param("title") String title,@Param("body") String body,@Param("roles") String roles,@Param("scopeType") String scopeType,@Param("scopeId") String scopeId,@Param("actorId") String actorId);
    @Update("UPDATE portal_notice SET status=#{to},published_at=CASE WHEN #{to}='PUBLISHED' THEN CURRENT_TIMESTAMP(3) ELSE published_at END,updated_by=#{actorId},updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND status=#{from}")
    int noticeStatus(@Param("id") String id,@Param("from") String from,@Param("to") String to,@Param("actorId") String actorId);
    @Insert("INSERT INTO portal_notice_read(id,notice_id,account_id,read_at,created_by,updated_by) VALUES(#{id},#{noticeId},#{accountId},CURRENT_TIMESTAMP(3),#{accountId},#{accountId})")
    int readNotice(@Param("id") String id,@Param("noticeId") String noticeId,@Param("accountId") String accountId);
    @Insert("INSERT INTO portal_guide(id,guide_code,title,enabled,created_by,updated_by) VALUES(#{id},#{code},#{title},TRUE,#{actorId},#{actorId})")
    int createGuide(@Param("id") String id,@Param("code") String code,@Param("title") String title,@Param("actorId") String actorId);
    @Select("SELECT id FROM portal_guide WHERE id=#{id} AND enabled=TRUE FOR UPDATE") String lockGuide(String id);
    @Select("SELECT COALESCE(MAX(version_no),0) FROM portal_guide_version WHERE guide_id=#{id}") int latestVersion(String id);
    @Insert("INSERT INTO portal_guide_version(id,guide_id,version_no,content,visible_roles,scope_type,scope_id,status,effective_from,effective_to,created_by,updated_by) VALUES(#{id},#{guideId},#{number},#{content},#{roles},#{scopeType},#{scopeId},'DRAFT',#{from},#{to},#{actorId},#{actorId})")
    int createVersion(@Param("id") String id,@Param("guideId") String guideId,@Param("number") int version,@Param("content") String content,@Param("roles") String roles,@Param("scopeType") String scopeType,@Param("scopeId") String scopeId,@Param("from") LocalDateTime from,@Param("to") LocalDateTime to,@Param("actorId") String actorId);
    @Update("UPDATE portal_guide_version SET status=#{to},updated_by=#{actorId},updated_at=CURRENT_TIMESTAMP(3) WHERE id=#{id} AND status=#{from}")
    int guideStatus(@Param("id") String id,@Param("from") String from,@Param("to") String to,@Param("actorId") String actorId);
    @Select("SELECT id FROM portal_guide_version WHERE guide_id=#{guideId} AND status='PUBLISHED' AND id<>#{versionId}") List<String> publishedVersions(@Param("guideId") String guideId,@Param("versionId") String versionId);
}

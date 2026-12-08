package com.campus.modules.lostfound.mapper;
import com.campus.modules.lostfound.model.LostFoundModels.*;
import org.apache.ibatis.annotations.*;
import java.util.List;
import java.time.LocalDateTime;
@Mapper
public interface LostFoundMapper {
 String POST="SELECT p.id,p.publisher_id,p.space_id,p.post_type,p.title,p.description,p.status,p.created_at,s.building_code,s.name AS space_name FROM lf_post p LEFT JOIN space_node s ON s.id=p.space_id ";
 String CLAIM="SELECT id,post_id,claimant_id,verification_note,status,handed_over_at,created_at FROM lf_claim ";
 String FILTER="<where><if test='mode == &quot;PUBLIC&quot;'>p.status='APPROVED'</if><if test='mode == &quot;MINE&quot;'> (p.publisher_id=#{actor} OR EXISTS (SELECT 1 FROM lf_claim c WHERE c.post_id=p.id AND c.claimant_id=#{actor}))</if><if test='buildings != null'> AND s.building_code IN <foreach collection='buildings' item='b' open='(' separator=',' close=')'>#{b}</foreach></if><if test='status != null and status != &quot;&quot;'> AND p.status=#{status}</if></where>";
 @Select(POST+"WHERE p.id=#{id}") Post find(String id);
 @Select(POST+"WHERE p.id=#{id} FOR UPDATE") Post lock(String id);
 @Select("<script>"+POST+FILTER+" ORDER BY p.created_at DESC,p.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
 List<Post> page(@Param("mode")String mode,@Param("actor")String actor,@Param("buildings")List<String> buildings,@Param("status")String status,@Param("offset")long offset,@Param("limit")int limit);
 @Select("<script>SELECT COUNT(*) FROM lf_post p LEFT JOIN space_node s ON s.id=p.space_id "+FILTER+"</script>")
 long count(@Param("mode")String mode,@Param("actor")String actor,@Param("buildings")List<String> buildings,@Param("status")String status);
 @Select("SELECT id FROM space_node WHERE (id=#{id} OR space_code=#{id}) AND enabled=TRUE LIMIT 1") String space(String id);
 @Insert("INSERT INTO lf_post(id,publisher_id,space_id,post_type,title,description,status,created_by,updated_by) VALUES(#{id},#{publisherId},#{spaceId},#{postType},#{title},#{description},#{status},#{publisherId},#{publisherId})") int insert(Post post);
 @Update("UPDATE lf_post SET status=#{status},updated_by=#{actor},updated_at=CURRENT_TIMESTAMP WHERE id=#{id}") int status(@Param("id")String id,@Param("status")String status,@Param("actor")String actor);
 @Select(CLAIM+"WHERE post_id=#{postId} ORDER BY created_at,id") List<Claim> claims(String postId);
 @Select(CLAIM+"WHERE id=#{id} AND post_id=#{postId}") Claim claim(@Param("postId")String postId,@Param("id")String id);
 @Insert("INSERT INTO lf_claim(id,post_id,claimant_id,verification_note,status,created_by,updated_by) VALUES(#{id},#{postId},#{claimantId},#{verificationNote},#{status},#{claimantId},#{claimantId})") int insertClaim(Claim claim);
 @Update("UPDATE lf_claim SET status=#{status},handed_over_at=#{handover},updated_by=#{actor},updated_at=CURRENT_TIMESTAMP WHERE id=#{id}") int claimStatus(@Param("id")String id,@Param("status")String status,@Param("handover")LocalDateTime handover,@Param("actor")String actor);
 @Update("UPDATE lf_claim SET status='REJECTED',updated_by=#{actor},updated_at=CURRENT_TIMESTAMP WHERE post_id=#{postId} AND id<>#{winner} AND status='PENDING'") int rejectOthers(@Param("postId")String postId,@Param("winner")String winner,@Param("actor")String actor);
}

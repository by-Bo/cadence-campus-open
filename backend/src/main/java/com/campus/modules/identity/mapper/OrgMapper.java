package com.campus.modules.identity.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OrgMapper {
    record OrgRow(String id, String orgCode, String orgName, String nodeType, String parentId,
                  boolean enabled, int memberCount) {}
    record MemberRow(String accountId, String accountNo, String displayName, String memberRole) {}

    List<OrgRow> selectOrgs(@Param("parentId") String parentId, @Param("nodeType") String nodeType,
                            @Param("offset") long offset, @Param("size") int size);
    long countOrgs(@Param("parentId") String parentId, @Param("nodeType") String nodeType);
    OrgRow selectOrg(@Param("id") String id);
    int insertOrg(@Param("id") String id, @Param("orgCode") String orgCode, @Param("orgName") String orgName,
                  @Param("nodeType") String nodeType, @Param("parentId") String parentId, @Param("actor") String actor);
    int updateOrg(@Param("id") String id, @Param("orgName") String orgName, @Param("enabled") boolean enabled,
                  @Param("actor") String actor);
    List<MemberRow> selectMembers(@Param("orgId") String orgId);
    int insertMember(@Param("id") String id, @Param("accountId") String accountId, @Param("orgId") String orgId,
                     @Param("memberRole") String memberRole, @Param("actor") String actor);
    String findMemberId(@Param("accountId") String accountId, @Param("orgId") String orgId);
    int deleteMember(@Param("id") String id);
    List<OrgRow> selectAllOrgs();
}

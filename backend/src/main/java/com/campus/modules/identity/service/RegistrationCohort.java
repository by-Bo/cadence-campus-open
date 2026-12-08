package com.campus.modules.identity.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.modules.academic.dto.EnrollmentAddRequest;
import com.campus.modules.academic.service.EnrollmentService;
import com.campus.modules.identity.mapper.OrgMapper;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Applies the server-configured class and timetable in the account registration transaction. */
@Service
public class RegistrationCohort {
    private final OrgMapper orgs;
    private final EnrollmentService enrollments;
    private final String orgId;
    private final List<String> teachingClassIds;

    public RegistrationCohort(OrgMapper orgs, EnrollmentService enrollments,
                              @Value("${campus.registration.default-org-id:}") String orgId,
                              @Value("${campus.registration.default-timetable-class-ids:}") String teachingClassIds) {
        this.orgs = orgs;
        this.enrollments = enrollments;
        this.orgId = orgId.strip();
        this.teachingClassIds = Arrays.stream(teachingClassIds.split(","))
                .map(String::strip).filter(id -> !id.isEmpty()).distinct().sorted().toList();
    }

    public void attach(String accountId) {
        if (orgId.isEmpty()) return;

        var org = orgs.selectOrg(orgId);
        if (org == null || !org.enabled() || !"CLASS".equals(org.nodeType())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "默认注册班级暂不可用，请联系管理员");
        }
        if (orgs.insertMember(Ids.next(), accountId, orgId, "student", accountId) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "注册班级写入失败");
        }
        for (String teachingClassId : teachingClassIds) {
            enrollments.addStudent(teachingClassId, new EnrollmentAddRequest(accountId), null);
        }
    }
}

package com.campus.modules.attendance.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import java.util.Set;

/**
 * 考勤模块的身份与数据范围校验。
 *
 * <p>身份只来自 {@link Actor}（由认证层从服务端会话解析），不接受请求参数里的
 * teacherId / studentId / accountId。教师只能管理本人任教的教学班；教务与系统管理员可跨班管理。</p>
 */
public final class AttendanceAuthorization {

    public static final String ROLE_STUDENT = "student";
    public static final String ROLE_TEACHER = "teacher";
    public static final String ROLE_ACADEMIC = "academic";
    public static final String ROLE_ADMIN = "admin";

    private static final Set<String> STAFF_ROLES = Set.of(ROLE_TEACHER, ROLE_ACADEMIC, ROLE_ADMIN);
    private static final Set<String> ADMIN_LIKE_ROLES = Set.of(ROLE_ACADEMIC, ROLE_ADMIN);

    private AttendanceAuthorization() {
    }

    public static void requireStaff(Actor actor) {
        Actor required = requireActor(actor);
        if (!STAFF_ROLES.contains(required.role())) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }

    public static void requireStudent(Actor actor) {
        Actor required = requireActor(actor);
        if (!ROLE_STUDENT.equals(required.role())) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }

    /**
     * 班级管理权限：教务/管理员放行；教师必须是该教学班的任课教师。
     */
    public static void requireClassManager(Actor actor, String teacherId) {
        Actor required = requireActor(actor);
        if (!STAFF_ROLES.contains(required.role())) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
        if (ADMIN_LIKE_ROLES.contains(required.role())) {
            return;
        }
        if (teacherId != null && teacherId.equals(required.accountId())) {
            return;
        }
        throw new BizException(ErrorCode.AUTH_FORBIDDEN);
    }

    public static boolean isTeacher(Actor actor) {
        return actor != null && ROLE_TEACHER.equals(actor.role());
    }

    public static String accountId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }

    private static Actor requireActor(Actor actor) {
        if (actor == null) {
            throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        }
        return actor;
    }
}

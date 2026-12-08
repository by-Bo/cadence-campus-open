package com.campus.modules.ai.identity;

import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.identity.service.IdentityService;
import com.campus.modules.identity.dto.IdentityRequests.AccountCreateRequest;
import com.campus.modules.identity.dto.IdentityViews.AccountView;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminIdentityAssistantTest {
    @ParameterizedTest
    @ValueSource(strings={"不要删除账号A001","创建管理员账号，姓名张三，账号A001","删除账号A001和A002","删除账号A001，A002","查询账号A001再删除账号A001","如果删除账号A001","创建学生账号，姓名张三，学号A001，密码123456","创建学生账号，姓名张三，学号A001，所属学院A","删除所有账号","查询账号A001、账号A002","别把账号A001恢复","恢复账号A001、学号A002","将账号A001恢复为停用状态"})
    void rejectsAmbiguityAndPrivilegedInstructions(String input) {
        assertThrows(BizException.class,()->AdminAccountIntent.parse(input));
    }
    @Test void recognizesSupportedCommands(){
        var c=AdminAccountIntent.parse("请创建一个学生账号，姓名：张三，学号：20260001");
        assertEquals(AdminAccountIntent.Action.CREATE,c.action());
        assertEquals("student",c.role());assertEquals("张三",c.name());assertEquals("20260001",c.accountNo());
        assertEquals("teacher",AdminAccountIntent.parse("创建教师账号，姓名李四，工号T001").role());
        assertEquals(AdminAccountIntent.Action.DISABLE,AdminAccountIntent.parse("删除账号 A001").action());
        assertEquals(AdminAccountIntent.Action.QUERY,AdminAccountIntent.parse("查询账号A001").action());
        assertEquals(AdminAccountIntent.Action.QUERY,AdminAccountIntent.parse("帮我查一下学号 A001 的启用状态").action());
        assertEquals(AdminAccountIntent.Action.ENABLE,AdminAccountIntent.parse("帮我恢复学号 A001 的账号").action());
        assertEquals(AdminAccountIntent.Action.ENABLE,AdminAccountIntent.parse("把已停用的账号 A001 重新启用").action());
    }
    @Test void previewAndConfirmationAreSessionBoundAndSingleUse(){
        IdentityService identity=mock(IdentityService.class);AdminIntentModel model=mock(AdminIntentModel.class);
        when(identity.accountByNumberForAssistant(any(),eq("A001"))).thenReturn(Optional.empty());
        when(model.classify(any())).thenReturn("LOCAL");
        when(identity.createAccount(any(),any())).thenReturn(new AccountView("new","A001","张三",true,true,0,List.of("student"),List.of()));
        AdminIdentityAssistant assistant=new AdminIdentityAssistant(identity,model);
        var perms=Set.of("identity:admin","identity:read","identity:write");
        Actor a=new Actor("admin-01","admin","session-one",List.of(new Scope("ALL","*")),perms);
        Actor other=new Actor("admin-01","admin","session-two",a.scopes(),perms);
        var p=assistant.preview(a,"创建学生账号，姓名张三，学号A001");
        verify(identity,never()).createAccount(any(),any());
        assertThrows(BizException.class,()->assistant.confirm(other,p.ticket(),true));
        assertThrows(BizException.class,()->assistant.confirm(a,p.ticket(),false));
        var done=assistant.confirm(a,p.ticket(),true);
        assertNotNull(done.initialPassword());
        var captor=org.mockito.ArgumentCaptor.forClass(AccountCreateRequest.class);
        verify(identity).createAccount(eq(a),captor.capture());
        assertEquals(List.of("student"),captor.getValue().roles());
        assertEquals("SELF",captor.getValue().scopeType());
        assertThrows(BizException.class,()->assistant.confirm(a,p.ticket(),true));
        Actor scoped=new Actor(a.accountId(),a.role(),a.sessionId(),List.of(new Scope("SELF","admin-01")),perms);
        assertThrows(BizException.class,()->assistant.preview(scoped,"查询账号A001"));
    }
}

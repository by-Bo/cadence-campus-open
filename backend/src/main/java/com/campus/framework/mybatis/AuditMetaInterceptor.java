package com.campus.framework.mybatis;

import com.campus.framework.aop.DataScopeContext;
import java.util.Map;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.*;
import org.springframework.stereotype.Component;

/** Opt-in audit field binding for named map parameters; no SQL rewriting or arbitrary entity mutation. */
@Component
@Intercepts(@Signature(type=Executor.class, method="update", args={MappedStatement.class,Object.class}))
public class AuditMetaInterceptor implements Interceptor {
    @Override @SuppressWarnings("unchecked")
    public Object intercept(Invocation invocation) throws Throwable {
        var actor = DataScopeContext.current();
        var statement = (MappedStatement) invocation.getArgs()[0];
        if (actor != null && invocation.getArgs()[1] instanceof Map<?,?> raw) {
            Map<String,Object> params = (Map<String,Object>) raw;
            var command = statement.getSqlCommandType();
            // Only explicit named parameters are affected. Creator is immutable on update; values
            // supplied by a request are not trusted to override verified authorship.
            if (command == SqlCommandType.INSERT && params.containsKey("createdBy")) params.put("createdBy", actor.accountId());
            if ((command == SqlCommandType.INSERT || command == SqlCommandType.UPDATE) && params.containsKey("updatedBy")) {
                params.put("updatedBy", actor.accountId());
            }
        }
        return invocation.proceed();
    }
}

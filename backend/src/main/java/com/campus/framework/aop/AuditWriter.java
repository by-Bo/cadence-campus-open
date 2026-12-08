package com.campus.framework.aop;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
/** Public write contract. Deliberately records metadata, never arguments, credentials or business text. */
@Service
public class AuditWriter {
    private final JdbcTemplate jdbc;
    public AuditWriter(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @Transactional(propagation=Propagation.MANDATORY)
    public void inTransaction(Actor actor,String module,String action,String bizId,String outcome,long elapsed){write(actor,module,action,bizId,outcome,elapsed);}
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void independent(Actor actor,String module,String action,String bizId,String outcome,long elapsed){write(actor,module,action,bizId,outcome,elapsed);}
    private void write(Actor a,String module,String action,String id,String outcome,long elapsed){
        jdbc.update("INSERT INTO sys_audit_log (id,actor_id,active_role,module_name,action_code,biz_id,trace_id,outcome,duration_ms,created_by,updated_by) VALUES (?,?,?,?,?,?,?,?,?,?,?)",Ids.next(),a==null?null:a.accountId(),a==null?null:a.role(),module,action,id,MDC.get("traceId"),outcome,elapsed,a==null?null:a.accountId(),a==null?null:a.accountId());
    }
}

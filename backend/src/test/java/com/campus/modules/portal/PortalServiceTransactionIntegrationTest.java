package com.campus.modules.portal;

import com.campus.framework.aop.ActorAccess;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.portal.dto.PortalModels.*;
import com.campus.modules.portal.mapper.PortalMapper;
import com.campus.modules.portal.model.GuideChanged;
import com.campus.modules.portal.service.PortalService;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.jdbc.ScriptRunner;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Minimal genuine Spring transaction context + H2 / MyBatis, without Boot startup or teammate dependencies. */
class PortalServiceTransactionIntegrationTest {
    @Test void replacementAndSynchronousFailureRollback() {
        try(var context=new AnnotationConfigApplicationContext(Config.class)){
            PortalService portal=context.getBean(PortalService.class);
            ObservingListener listener=context.getBean(ObservingListener.class);
            String code="policy-test";
            var first=portal.createGuide(input(code,"最初版本"));
            assertEquals("DRAFT",first.status());
            assertEquals("PUBLISHED",portal.guideStatus(first.versionId(),true).status());
            var next=portal.newVersion(first.id(),input(code,"更新版本"));
            listener.reject=next.versionId();
            assertThrows(RuntimeException.class,()->portal.guideStatus(next.versionId(),true));
            assertEquals("PUBLISHED",portal.guide(true,first.versionId()).status());
            assertEquals("DRAFT",portal.guide(true,next.versionId()).status());
            listener.reject=null;listener.events.clear();
            assertEquals("PUBLISHED",portal.guideStatus(next.versionId(),true).status());
            assertEquals("WITHDRAWN",portal.guide(true,first.versionId()).status());
            assertEquals(2,listener.events.size());
            assertFalse(listener.events.get(0).published());
            assertEquals("WITHDRAWN",listener.events.get(0).version().status());
            assertTrue(listener.events.get(1).published());
            assertEquals("WITHDRAWN",portal.guideStatus(next.versionId(),false).status());
        }
    }
    private GuideInput input(String code,String body){return new GuideInput(code,"测试指南",body,new Audience(List.of("*"),"ALL","*"),null,null);}

    @org.springframework.context.annotation.Configuration(proxyBeanMethods=false)
    @EnableTransactionManagement(proxyTargetClass=true)
    static class Config {
        @Bean DataSource dataSource() throws Exception {
            var source=new JdbcDataSource();source.setURL("jdbc:h2:mem:portal-service-"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1");source.setUser("sa");
            try(var c=source.getConnection()){
                var runner=new ScriptRunner(c);runner.setStopOnError(true);runner.setLogWriter(null);runner.setErrorLogWriter(null);
                try(var reader=Resources.getResourceAsReader("sql/modules/identity/schema.sql")){runner.runScript(reader);}
                try(var reader=Resources.getResourceAsReader("sql/modules/portal/schema.sql")){runner.runScript(reader);}
                try(var ps=c.prepareStatement("INSERT INTO sys_account(id,account_no,display_name) VALUES('admin-test','a-test','测试管理员')")){ps.executeUpdate();}
                c.commit();
            }
            return source;
        }
        @Bean PlatformTransactionManager transactionManager(DataSource dataSource){return new DataSourceTransactionManager(dataSource);}
        @Bean SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
            var configuration=new org.apache.ibatis.session.Configuration(new Environment("portal-service",new SpringManagedTransactionFactory(),dataSource));
            try(var r=Resources.getResourceAsStream("mapper/portal/PortalMapper.xml")){
                new XMLMapperBuilder(r,configuration,"mapper/portal/PortalMapper.xml",configuration.getSqlFragments()).parse();
            }
            return new SqlSessionFactoryBuilder().build(configuration);
        }
        @Bean PortalMapper portalMapper(SqlSessionFactory factory){return new SqlSessionTemplate(factory).getMapper(PortalMapper.class);}
        @Bean AuthContext auth(){return ()->new Actor("admin-test","admin","test-session",List.of(new Scope("ALL","*")),Set.of());}
        @Bean ActorAccess actors(ObjectProvider<AuthContext> auth){return new ActorAccess(auth);}
        @Bean PortalService portal(PortalMapper mapper,ActorAccess actors,ApplicationEventPublisher publisher){return new PortalService(mapper,actors,publisher);}
        @Bean ObservingListener listener(){return new ObservingListener();}
    }
    static class ObservingListener {
        String reject;final List<GuideChanged> events=new ArrayList<>();
        @EventListener public void receive(GuideChanged event){
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            events.add(event);
            if(event.published() && event.version().versionId().equals(reject))throw new IllegalStateException("test-only rollback");
        }
    }
}

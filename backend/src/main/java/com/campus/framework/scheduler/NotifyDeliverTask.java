package com.campus.framework.scheduler;
import com.campus.modules.notify.service.impl.NotificationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;
@Component
@ConditionalOnProperty(name="campus.scheduler.enabled",havingValue="true",matchIfMissing=true)
public class NotifyDeliverTask {
    private final NotificationService service;
    public NotifyDeliverTask(NotificationService service){this.service=service;}
    @Scheduled(fixedDelayString="${campus.notify.scan-ms:5000}",initialDelayString="${campus.notify.initial-delay-ms:30000}")
    public void scan(){for(String id:service.due())try{service.deliverOne(id);}catch(RuntimeException e){try{service.recordFailure(id,"投递失败："+e.getClass().getSimpleName());}catch(RuntimeException retry){LoggerFactory.getLogger(getClass()).warn("Notification retry record unavailable");}}}
}

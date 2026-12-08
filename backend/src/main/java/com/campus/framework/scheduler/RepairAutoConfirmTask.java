package com.campus.framework.scheduler;
import com.campus.modules.repair.service.impl.RepairService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;
@Component
@ConditionalOnProperty(name="campus.scheduler.enabled",havingValue="true",matchIfMissing=true)
public class RepairAutoConfirmTask{
 private final RepairService service;
 public RepairAutoConfirmTask(RepairService service){this.service=service;}
 @Scheduled(fixedDelayString="${campus.repair.scan-ms:60000}",initialDelayString="${campus.repair.initial-delay-ms:30000}") public void scan(){for(String id:service.due())try{service.autoConfirm(id);}catch(RuntimeException e){LoggerFactory.getLogger(getClass()).warn("Repair auto-confirm failed: {}", e.getClass().getSimpleName());}}
}

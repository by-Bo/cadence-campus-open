package com.campus.modules.ai.service;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.ai.mapper.AiMapper;
import com.campus.modules.portal.model.GuideChanged;
import com.campus.modules.portal.service.*;
import com.campus.modules.portal.service.GuideReadService.GuideSection;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.LocalDateTime;
import java.util.*;
@Service
public class KnowledgeService {
    private final AiMapper mapper;
    public KnowledgeService(AiMapper mapper){this.mapper=mapper;}
    @EventListener @Transactional(propagation=Propagation.MANDATORY)
    public void onGuideChanged(GuideChanged event){var v=event.version();if(!event.published()){mapper.disable(v.versionId(),event.actorId());return;}
        // Version rows are immutable once published; replacing draft chunks is safe within the same transaction.
        mapper.removeUnpublished(v.versionId());
        for(var section:PortalService.sections(v))mapper.insertChunk(Ids.next(),v.versionId(),section.anchor(),section.text(),v.visibleRoles(),v.effectiveFrom(),v.effectiveTo(),event.actorId());
    }
    private static final List<List<String>> GROUPS=List.of(
        List.of("教室","场地","空教室","会议室","预约","查场","借用","自习","投影","投影仪","研讨","研讨室","纸质","爽约","宽限期","核销","凭证","取消","退订","审批"),
        List.of("调课","覆盖","内部","细则"),
        List.of("寒假","临时","开放通知"),
        List.of("请假","销假","缺勤","假条","离校","撤回","辅导员"),
        List.of("报修","维修","故障","损坏","坏了","返修","自动确认"),
        List.of("成绩","成绩单","分数","学分","考试","权重","更正"),
        List.of("宿舍","床位","住宿","调宿"),
        List.of("活动","报名","名额"),
        List.of("失物","招领","丢失","认领"),
        List.of("密码","账号","登录","找回","改密","重置码","学号"),
        List.of("签到","考勤","打卡"));
    public static List<String> terms(String question){
        String q=question==null?"":question.toLowerCase(Locale.ROOT);Set<String> out=new LinkedHashSet<>();
        for(List<String> group:GROUPS)if(group.stream().anyMatch(q::contains)){group.stream().filter(q::contains).forEach(out::add);out.addAll(group);}
        if(out.isEmpty()){
            String cleaned=q.replaceAll("(请问|有什么|什么|怎么|如何|要求|可以|需要|是否|是不是|能否|吗|呢|的|了)"," ");
            for(String token:cleaned.split("[\\s,，。；、！？?!.:：]+")){
                if(token.length()>=2&&token.length()<=16&&token.matches("[\\p{IsHan}a-zA-Z]+")){
                    out.add(token);
                    if(token.length()>4&&token.matches("\\p{IsHan}+")){
                        for(int i=0;i<=token.length()-3;i+=2)out.add(token.substring(i,Math.min(i+3,token.length())));
                    }
                }
            }
        }
        return out.stream().limit(25).toList();
    }
    public List<GuideSection> retrieve(String question,Actor actor,LocalDateTime now){List<String> t=terms(question);if(t.isEmpty())return List.of();
        List<GuideSection> found=mapper.search(actor,now,t);
        return found.stream().sorted(Comparator.<GuideSection>comparingInt(x->score(x,t,question)).reversed().thenComparing(GuideSection::versionId).thenComparing(GuideSection::anchor)).limit(5).toList();
    }
    private int score(GuideSection x,List<String> terms,String q){int s=0;for(String t:terms){int weight=q.contains(t)?5:1;if(x.title().contains(t))s+=3*weight;if(x.text().contains(t))s+=weight;}return s;}
}

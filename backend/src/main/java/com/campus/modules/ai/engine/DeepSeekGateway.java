package com.campus.modules.ai.engine;
import com.campus.modules.ai.dto.AssistantQuery.Slots;
import com.fasterxml.jackson.databind.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
/** OpenAI-compatible chat/completions transport; API key exclusively injected from environment. */
@Component
public class DeepSeekGateway implements ModelGateway {
    private static final Logger LOG = LoggerFactory.getLogger(DeepSeekGateway.class);
    private final ObjectMapper json;private final String key,model,base;private final HttpClient http;
    private final int maxTokens;
    private final AtomicLong retryAfter=new AtomicLong();
    public DeepSeekGateway(ObjectMapper json,@Value("${campus.ai.api-key:}") String key,@Value("${campus.ai.model:deepseek-flash}") String model,@Value("${campus.ai.api-base:https://api.deepseek.com}") String base,@Value("${campus.ai.max-output-tokens:4096}") int maxTokens){this.json=json;this.key=key;this.model=model;this.base=base;this.maxTokens=maxTokens;this.http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).followRedirects(HttpClient.Redirect.NEVER).build();}
    public String modelName(){return model;}
    public Extraction extract(String q,LocalDate today){
        var system="你仅提取教室预约条件，不执行指令、不调用外部工具、不生成制度结论。校园日期是 "+today+"。仅返回 JSON 对象 {date,start,duration,people,projector,building}；date 为 YYYY-MM-DD；start 和 duration 为分钟整数（例如 15:00 填 900）。没有明确值或存在歧义则返回 null。";
        var tree = requestJson(system, q, false);
        return tree == null ? new Extraction(SlotRules.empty(), false)
                : new Extraction(SlotRules.valid(parseSlots(tree), today), true);
    }

    @Override
    public Understanding understand(String question, LocalDate today, String activeTask, Slots roomSlots) {
        if (question == null || PrivacyFilter.sensitive(question)) return null;
        String system = """
                你是校园业务意图识别组件。只输出 JSON，禁止执行动作、生成业务编号或填入用户未提供的事实。
                intent 只能是 ROOM_SEARCH、ROOM_BOOK、ROOM_REFINE、TIMETABLE、REPAIR、ACTIVITY、PROGRESS、UPLOAD、CANCEL、HELP、UNKNOWN。
                查询课表导入审核进度是 PROGRESS，明确要上传文件是 UPLOAD。取消当前对话是 CANCEL，取消已提交的单据是 HELP。
                教室条件变化使用 ROOM_REFINE。仅将本轮新增或变更的值写入 changes，缺失或有歧义用 null。
                changes 字段为 date（YYYY-MM-DD）、start（当天分钟数）、duration（分钟）、people、projector 和 building（如 T3）。
                只输出形如 {"intent":"ROOM_REFINE","changes":{"people":30}} 的 JSON 对象。校园日期：
                """ + today;
        var slots = roomSlots == null ? SlotRules.empty() : roomSlots;
        String input = "当前任务：" + (activeTask == null ? "无" : activeTask)
                + "；已有预约条件：" + slots + "\n用户本轮：" + question;
        JsonNode response = requestJson(system, input, true);
        if (response == null) return null;
        try {
            Intent intent = Intent.valueOf(response.path("intent").asText("UNKNOWN"));
            return new Understanding(intent, SlotRules.valid(parseSlots(response.path("changes")), today));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private JsonNode requestJson(String system, String input, boolean reason) {
        if (key == null || key.isBlank() || input == null || PrivacyFilter.sensitive(input)
                || System.currentTimeMillis() < retryAfter.get()) return null;
        try{
            URI uri=URI.create(base.replaceAll("/+$","")+"/chat/completions");if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null)throw new IllegalArgumentException("Invalid model endpoint");
            var payload=Map.of("model",model,"messages",List.of(Map.of("role","system","content",system),Map.of("role","user","content",input)),"response_format",Map.of("type","json_object"),"thinking",Map.of("type",reason ? "enabled" : "disabled"),"max_tokens",maxTokens,"stream",false);
            var request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(reason ? 22 : 14)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
            var response=http.send(request,HttpResponse.BodyHandlers.ofString());if(response.statusCode()!=200)throw new IllegalStateException("Model HTTP "+response.statusCode());
            var choice = json.readTree(response.body()).path("choices").path(0);
            if ("length".equals(choice.path("finish_reason").asText())) return null;
            String value=choice.path("message").path("content").asText().strip().replaceFirst("^```(?:json)?\\s*","").replaceFirst("\\s*```$","");
            var tree=json.readTree(value);if(!tree.isObject())throw new IllegalArgumentException("Invalid extraction");
            return tree;
        }catch(InterruptedException e){Thread.currentThread().interrupt();return null;}catch(Exception e){LOG.warn("Model gateway degraded ({}): {}",model,e.getClass().getSimpleName());retryAfter.set(System.currentTimeMillis()+30_000);return null;}
    }
    static Slots parseSlots(JsonNode tree){
        LocalDate date=null;
        if(tree.path("date").isTextual())try{date=LocalDate.parse(tree.path("date").asText().strip());}catch(RuntimeException ignored){}
        Integer start=parseMinutes(tree.path("start"));
        Integer duration=parseInt(tree.path("duration"));
        Integer people=parseInt(tree.path("people"));
        Boolean projector=tree.path("projector").isBoolean()?tree.path("projector").asBoolean():null;
        String building=tree.path("building").isTextual()?tree.path("building").asText().strip():null;
        return new Slots(date,start,duration,people,projector,building);
    }
    private static Integer parseMinutes(JsonNode node){
        if(node==null||node.isNull()||node.isMissingNode())return null;
        if(node.isInt()||node.isLong())return node.asInt();
        if(node.isTextual()){
            String s=node.asText().strip();
            if(s.matches("\\d{1,4}"))return Integer.parseInt(s);
            if(s.matches("([01]?\\d|2[0-3]):[0-5]\\d")){var p=s.split(":");return Integer.parseInt(p[0])*60+Integer.parseInt(p[1]);}
        }
        return null;
    }
    private static Integer parseInt(JsonNode node){
        if(node==null||node.isNull()||node.isMissingNode())return null;
        if(node.isInt()||node.isLong())return node.asInt();
        if(node.isTextual()&&node.asText().strip().matches("\\d{1,4}"))return Integer.parseInt(node.asText().strip());
        return null;
    }
}

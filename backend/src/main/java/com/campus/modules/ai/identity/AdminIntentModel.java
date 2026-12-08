package com.campus.modules.ai.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Semaphore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** DeepSeek only sees whitelisted action words and categorical flags. It cannot supply parameters or execute operations. */
@Component
public class AdminIntentModel {
    private final ObjectMapper json;
    private final String key,model;
    private final Semaphore concurrent=new Semaphore(2);
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
    public AdminIntentModel(ObjectMapper json,@Value("${campus.ai.api-key:}")String key,@Value("${campus.ai.model:deepseek-flash}")String model){
        this.json=json;this.key=key;this.model=model;
    }
    public String classify(AdminAccountIntent.Command command){
        if(key==null||key.isBlank()||!concurrent.tryAcquire())return "LOCAL";
        try{
            // No original instruction, identifiers, names or password fields leave the server.
            var words=String.join(" ",command.publicActionWords());
            var payload=Map.of("model",model,"messages",List.of(
                Map.of("role","system","content","仅根据操作词分类，严格只输出 CREATE、ENABLE、DISABLE、QUERY 之一。删除、停用、注销为 DISABLE；恢复、解封、重新启用、重新激活为 ENABLE；创建、新建、添加为 CREATE；查询、查看、查一下、看看为 QUERY。"),
                Map.of("role","user","content","操作词："+words+"；类别："+(command.role()==null?"未知":command.role()))),
                "thinking",Map.of("type","disabled"),"max_tokens",1024,"stream",false);
            var req=HttpRequest.newBuilder(URI.create("https://api.deepseek.com/chat/completions")).timeout(Duration.ofSeconds(7))
                .header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
            var response=http.send(req,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()!=200)return "LOCAL";
            String result=json.readTree(response.body()).path("choices").path(0).path("message").path("content").asText("").strip();
            return command.action().name().equals(result)?"DEEPSEEK":"LOCAL";
        }catch(InterruptedException e){Thread.currentThread().interrupt();return "LOCAL";}
        catch(Exception e){return "LOCAL";}finally{concurrent.release();}
    }
}

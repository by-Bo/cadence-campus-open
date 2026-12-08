package com.campus.modules.ai.welcome;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
/** Unauthenticated welcome FAQ: only an enumerated public topic is sent upstream, never credentials or free-form user text. */
@Service
public class WelcomeChatService {
 public enum Topic {
  GREETING("欢迎使用节律校园。可在师生端注册学生账号，也可使用已有校园账号登录。"),
  LOGIN("在登录页选择师生端或管理端，输入用户名、学号或工号和密码。教师和管理角色由管理员分配。"),
  DEMO("切换到本地演示后，可用页面提供的演示账号体验，或创建仅保存在当前浏览器的演示账号。"),
  RESET("点击登录页的找回密码入口，按页面流程完成身份核验后提交。不要向助手发送密码、验证码或证件信息。"),
  SERVICES("节律校园提供课表、签到、请假、报修、预约、活动、失物招领、校园消息和智能助手。真实业务需要登录并获得授权。"),
  HELP("我可以介绍登录、找回密码和平台功能。想开通普通学生账号，可以对我说“注册账号”并填写注册表单。");
  final String facts;Topic(String facts){this.facts=facts;}
 }
 public record Answer(String text,String mode){}
 private record Cache(String text,long expires){}
 private final ObjectMapper json; private final String key,model;
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).followRedirects(HttpClient.Redirect.NEVER).build();
 private final Map<Topic,Cache> cache=new ConcurrentHashMap<>();
 private final Semaphore concurrent=new Semaphore(2);
 public WelcomeChatService(ObjectMapper json,@Value("${campus.ai.api-key:}")String key,@Value("${campus.ai.model:deepseek-flash}")String model){this.json=json;this.key=key;this.model=model;}
 public Answer answer(Topic topic){
  if(topic==null)topic=Topic.HELP;
  Cache previous=cache.get(topic);if(previous!=null&&previous.expires()>System.currentTimeMillis())return new Answer(previous.text(),"DEEPSEEK");
  if(key==null||key.isBlank()||!concurrent.tryAcquire())return new Answer(topic.facts,"LOCAL");
  try{
   var payload=Map.of("model",model,"messages",List.of(Map.of("role","system","content","你是节律校园登录页的迎宾顾问。用简明中文回答当前主题，把可采取的下一步说清楚。只使用给定公开事实。不新增制度、链接、账号或承诺，不索取密码，不声称已执行操作。"),Map.of("role","user","content","主题："+topic.name()+"\n公开事实："+topic.facts)),"thinking",Map.of("type","disabled"),"max_tokens",1024,"stream",false);
   var request=HttpRequest.newBuilder(URI.create("https://api.deepseek.com/chat/completions")).timeout(Duration.ofSeconds(12)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
   var response=http.send(request,HttpResponse.BodyHandlers.ofString());
   if(response.statusCode()!=200)return new Answer(topic.facts,"LOCAL");
   var choice=json.readTree(response.body()).path("choices").path(0);
   String text=choice.path("message").path("content").asText("").strip();
   if(text.isEmpty()||text.length()>600||"length".equals(choice.path("finish_reason").asText()))return new Answer(topic.facts,"LOCAL");
   cache.put(topic,new Cache(text,System.currentTimeMillis()+600_000));return new Answer(text,"DEEPSEEK");
  }catch(InterruptedException e){Thread.currentThread().interrupt();return new Answer(topic.facts,"LOCAL");}
   catch(Exception e){return new Answer(topic.facts,"LOCAL");}
  finally{concurrent.release();}
 }
}

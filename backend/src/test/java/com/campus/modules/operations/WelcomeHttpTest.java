package com.campus.modules.operations;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties="campus.ai.api-key=")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class WelcomeHttpTest {
 @Autowired MockMvc mvc;@MockitoBean StringRedisTemplate redis;
 @Test void publicFaqUsesOnlyWhitelistedTopicAndRateLimit() throws Exception{
  when(redis.execute(any(RedisScript.class),anyList(),anyString(),anyString(),anyString())).thenReturn(1L);
  mvc.perform(post("/api/auth/welcome-chat").contentType("application/json").content("{\"topic\":\"DEMO\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.data.mode").value("LOCAL"));
  mvc.perform(post("/api/auth/welcome-chat").contentType("application/json").content("{\"topic\":\"UNKNOWN\"}"))
   .andExpect(status().isBadRequest());
  mvc.perform(get("/api/admin/notify/templates")).andExpect(status().isUnauthorized());
  when(redis.execute(any(RedisScript.class),anyList(),anyString(),anyString(),anyString())).thenReturn(0L);
  mvc.perform(post("/api/auth/welcome-chat").contentType("application/json").content("{\"topic\":\"LOGIN\"}")).andExpect(status().isTooManyRequests());
 }
}

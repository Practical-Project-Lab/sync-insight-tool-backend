package kr.co.plani.sysncinsight.api.tools.agentmem;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MemoryGatewayTest {
    private static final String BASE = "/api/tools/agentmem";
    private static final AtomicReference<String> REQUEST = new AtomicReference<>();
    private static final HttpServer CORE = startCore();

    @Autowired MockMvc mvc;
    @MockBean JwtDecoder tokens;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("tool.agentmem.core-base-url", () -> "http://127.0.0.1:" + CORE.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        CORE.stop(0);
    }

    @Test
    void protectedHistoryRequiresBearerAndReadScope() throws Exception {
        mvc.perform(get(BASE + "/v1/episodes"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false));
        token("insufficient", "other.read");
        mvc.perform(get(BASE + "/v1/episodes").header("Authorization", "Bearer insufficient"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("403"));
    }

    @Test
    void encodedEpisodeAndRepeatedQueryReachCoreWithNoBearer() throws Exception {
        token("authorized", "agentmem.read");
        mvc.perform(get(URI.create(BASE + "/v1/episodes/session%231?detail=L1&detail=L3"))
                        .header("Authorization", "Bearer authorized"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.episode_id").value("session#1"));
        assertThat(REQUEST.get()).isEqualTo("/v1/episodes/session%231?detail=L1&detail=L3 auth=null");
    }

    @Test
    void validationAndDisabledCoreKeepTheirFailureStatus() throws Exception {
        token("authorized", "agentmem.read");
        mvc.perform(post(BASE + "/v1/classify").header("Authorization", "Bearer authorized")
                        .contentType("application/json").content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        mvc.perform(post(BASE + "/v1/classify").header("Authorization", "Bearer authorized")
                        .contentType("application/json").content("{\"query\":\"Postgres\"}"))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.message").value("CLASSIFIER_FAILED"));
    }

    private void token(String value, String scope) {
        when(tokens.decode(value)).thenReturn(Jwt.withTokenValue(value).header("alg", "RS256")
                .subject("test-user").claim("scope", scope).build());
    }

    private static HttpServer startCore() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/episodes/", http -> respond(http, 200, "{\"episode_id\":\"session#1\"}"));
            server.createContext("/v1/classify", http -> respond(http, 503, "{\"error\":{\"code\":\"CLASSIFIER_FAILED\"}}"));
            server.start();
            return server;
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static void respond(HttpExchange http, int status, String body) throws IOException {
        try (http) {
            REQUEST.set(http.getRequestURI() + " auth=" + http.getRequestHeaders().getFirst("Authorization"));
            http.getRequestBody().close();
            http.getResponseHeaders().set("Content-Type", "application/json");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            http.sendResponseHeaders(status, bytes.length);
            http.getResponseBody().write(bytes);
        }
    }
}

package kr.co.plani.sysncinsight.api.tools.agentmem;

import com.fasterxml.jackson.databind.JsonNode;
import io.netty.channel.ChannelOption;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.TimeoutException;

@Component
final class CoreClient {
    private final String origin;
    private final WebClient client;
    private final Duration timeout;
    private final String coreToken;

    CoreClient(WebClient.Builder builder, GatewayProperties settings) throws IOException {
        URI base = settings.coreBaseUrl();
        if (base.getScheme() == null || !Set.of("http", "https").contains(base.getScheme())
                || base.getHost() == null || base.getUserInfo() != null || base.getRawQuery() != null
                || base.getRawFragment() != null || !Set.of("", "/").contains(base.getRawPath())) {
            throw new IllegalArgumentException("CORE_BASE_URL must be an HTTP(S) origin");
        }
        origin = base.getScheme() + "://" + base.getRawAuthority();
        timeout = settings.coreTimeout();
        coreToken = settings.coreTokenFile().isBlank() ? null : Files.readString(Path.of(settings.coreTokenFile())).strip();
        if (coreToken != null && coreToken.isBlank()) {
            throw new IllegalArgumentException("CORE_TOKEN_FILE is empty");
        }
        client = builder
                .clientConnector(new ReactorClientHttpConnector(HttpClient.create()
                        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 2000)))
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                .build();
    }

    CommonResponse<JsonNode> forward(HttpMethod method, String path, String query, JsonNode body) {
        URI target = URI.create(origin + path + (query == null ? "" : "?" + query));
        WebClient.RequestBodySpec request = client.method(method).uri(target).accept(MediaType.APPLICATION_JSON);
        if (coreToken != null) request.headers(headers -> headers.setBearerAuth(coreToken));
        WebClient.RequestHeadersSpec<?> outbound = body == null ? request : request.contentType(MediaType.APPLICATION_JSON).bodyValue(body);
        return outbound.exchangeToMono(response -> {
                    HttpStatusCode status = response.statusCode();
                    if (status.is2xxSuccessful()) {
                        return response.bodyToMono(JsonNode.class)
                                .switchIfEmpty(Mono.error(new ProxyFailure(HttpStatus.BAD_GATEWAY, "Core returned no JSON")))
                                .map(CommonResponse::success);
                    }
                    if ((status.is4xxClientError() && status.value() != 401 && status.value() != 403) || status.value() == 503) {
                        return response.bodyToMono(JsonNode.class)
                                .filter(error -> error.path("error").path("code").isTextual())
                                .switchIfEmpty(Mono.error(new ProxyFailure(HttpStatus.BAD_GATEWAY, "Invalid Core error response")))
                                .flatMap(error -> Mono.error(new ProxyFailure(status, error.path("error").path("code").asText())));
                    }
                    return Mono.error(new ProxyFailure(HttpStatus.BAD_GATEWAY, "Core request failed"));
                })
                .timeout(timeout)
                .onErrorMap(TimeoutException.class, error -> new ProxyFailure(HttpStatus.GATEWAY_TIMEOUT, "Core request timed out"))
                .onErrorMap(DataBufferLimitException.class, error -> new ProxyFailure(HttpStatus.PAYLOAD_TOO_LARGE, "RESPONSE_TOO_LARGE"))
                .onErrorMap(error -> !(error instanceof ProxyFailure), error -> new ProxyFailure(HttpStatus.BAD_GATEWAY, "Core is unavailable or returned invalid data"))
                .block();
    }
}

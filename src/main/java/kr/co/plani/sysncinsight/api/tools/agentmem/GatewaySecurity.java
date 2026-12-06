package kr.co.plani.sysncinsight.api.tools.agentmem;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.SupplierJwtDecoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Configuration(proxyBeanMethods = false)
class GatewaySecurity {
    @Bean
    JwtDecoder jwtDecoder(GatewayProperties settings) {
        String issuer = settings.jwtIssuerUri();
        String audience = settings.jwtAudience();
        if (issuer.isBlank() || audience.isBlank()) {
            return token -> { throw new BadJwtException("JWT is not configured"); };
        }
        return new SupplierJwtDecoder(() -> {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuer).build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),
                    new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull),
                    new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, aud -> aud != null && aud.contains(audience))));
            return decoder;
        });
    }

    @Bean
    SecurityFilterChain gatewayChain(HttpSecurity http, JwtDecoder decoder, ObjectMapper json) throws Exception {
        var bearerEntry = new BearerTokenAuthenticationEntryPoint();
        var bearerDenied = new BearerTokenAccessDeniedHandler();
        return http
                .csrf(csrf -> csrf.disable()) // Stateless Bearer auth; no cookies or HTTP session.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/health").permitAll()
                        .requestMatchers(MemoryController.BASE_PATH + "/**").hasAuthority("SCOPE_agentmem.read")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource
                        .jwt(jwt -> jwt.decoder(decoder))
                        .authenticationEntryPoint((request, response, error) -> {
                            // Do not include issuer diagnostics, token data, or upstream exceptions in responses.
                            bearerEntry.commence(request, response, new org.springframework.security.authentication.BadCredentialsException("Bearer token required"));
                            writeError(response, json, "Bearer token required or invalid");
                        })
                        .accessDeniedHandler((request, response, error) -> {
                            bearerDenied.handle(request, response, error);
                            writeError(response, json, "agentmem.read permission required");
                        }))
                .build();
    }

    private static void writeError(HttpServletResponse response, ObjectMapper json, String message) throws IOException {
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), CommonResponse.failure(response.getStatus(), message));
    }
}

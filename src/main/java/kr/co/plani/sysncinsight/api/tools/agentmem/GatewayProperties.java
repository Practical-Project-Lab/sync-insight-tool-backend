package kr.co.plani.sysncinsight.api.tools.agentmem;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("tool.agentmem")
record GatewayProperties(URI coreBaseUrl, Duration coreTimeout, String coreTokenFile, String jwtIssuerUri, String jwtAudience) {}

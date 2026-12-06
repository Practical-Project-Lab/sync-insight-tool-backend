package kr.co.plani.sysncinsight.api.tools.agentmem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AgentMemoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgentMemoryApplication.class, args);
    }
}

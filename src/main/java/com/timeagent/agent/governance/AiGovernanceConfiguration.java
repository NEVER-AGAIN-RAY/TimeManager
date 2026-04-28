package com.timeagent.agent.governance;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiGovernanceProperties.class)
public class AiGovernanceConfiguration {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService aiCallExecutor() {
        return Executors.newFixedThreadPool(4);
    }
}

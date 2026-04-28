package com.timeagent.wechat;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "time-agent.wechat")
public class WechatCommandProperties {

    @Min(1)
    private long dedupWindowMinutes = 1;

    @Min(1)
    private long sessionTtlMinutes = 30;

    @Min(1)
    private int disambiguationCandidateLimit = 3;

    private String activeChannel = "wechaty";

    @Min(1)
    private int sendMaxAttempts = 3;

    @Min(50)
    private long sendRetryInitialDelayMs = 200;
}

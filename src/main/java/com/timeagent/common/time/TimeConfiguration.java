package com.timeagent.common.time;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfiguration {

    @Bean
    public Clock appClock(@Value("${time-agent.timezone:Asia/Shanghai}") String defaultTimeZone) {
        return Clock.system(ZoneId.of(defaultTimeZone));
    }
}

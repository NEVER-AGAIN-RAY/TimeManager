package com.timeagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class TimeAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(TimeAgentApplication.class, args);
    }
}

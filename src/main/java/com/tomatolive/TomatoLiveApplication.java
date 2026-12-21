package com.tomatolive;

import com.tomatolive.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class TomatoLiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(TomatoLiveApplication.class, args);
    }
}

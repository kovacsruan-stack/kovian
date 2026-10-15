package com.kovian.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class KovianApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(KovianApiApplication.class, args);
    }
}

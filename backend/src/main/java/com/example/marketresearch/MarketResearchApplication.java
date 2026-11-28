package com.example.marketresearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MarketResearchApplication {
    public static void main(String[] args) { SpringApplication.run(MarketResearchApplication.class, args); }
}

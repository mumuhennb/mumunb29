package com.qingka.minimal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class App {
    public static void main(String[] args) {
        // Force backend HTTP port to 8080 to keep frontend proxy and backend endpoint consistent.
        System.setProperty("server.port", "8080");
        SpringApplication.run(App.class, args);
    }
}

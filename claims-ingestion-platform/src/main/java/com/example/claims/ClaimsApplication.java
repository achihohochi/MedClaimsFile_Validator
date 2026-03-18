package com.example.claims;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ClaimsApplication {

    private static final Logger log = LoggerFactory.getLogger(ClaimsApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ClaimsApplication.class, args);
        log.info("Claims Ingestion Platform started on 127.0.0.1:8080");
    }
}

package com.example.yxtyg;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the 一线体验官 work effort verification backend. */
@MapperScan("com.example.yxtyg.mapper")
@SpringBootApplication
public class YxtygAdminApplication {

    /**
     * Boots the Spring application on port 10010.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(YxtygAdminApplication.class, args);
    }
}

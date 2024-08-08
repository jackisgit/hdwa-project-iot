package com.hdwa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * @author liurs
 * @since 2023/8/29
 */
@SpringBootApplication
@EnableScheduling
public class HdwaProjectIotApplication {

    public static void main(String[] args) {
        SpringApplication.run(HdwaProjectIotApplication.class, args);
    }
}

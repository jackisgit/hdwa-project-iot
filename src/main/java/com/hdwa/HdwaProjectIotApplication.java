package com.hdwa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * @author liurs
 * @since 2023/8/29
 */
@SpringBootApplication
public class HdwaProjectIotApplication {

    public static void main(String[] args) {
        SpringApplication.run(HdwaProjectIotApplication.class, args);
    }

    @Bean("MqttTaskExecutor")
    public ThreadPoolTaskExecutor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(40); // 核心线程数
        executor.setMaxPoolSize(80); // 最大线程数
        executor.setKeepAliveSeconds(30); // 非核心线程活跃时间
        executor.setQueueCapacity(1000); // 队列容量
        executor.setThreadNamePrefix("mqtt-executor-"); // 设置线程的前缀名
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.DiscardOldestPolicy()); // 设置拒绝策略
        executor.setWaitForTasksToCompleteOnShutdown(false); // 是否在任务执行完后关闭线程池
        executor.initialize();
        return executor;
    }

}

package com.business.emailbusiness;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync // ⭐ 关键：开启异步任务支持，让群发在后台静默运行
@SpringBootApplication
public class EmailBusinessApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmailBusinessApplication.class, args);
    }

}
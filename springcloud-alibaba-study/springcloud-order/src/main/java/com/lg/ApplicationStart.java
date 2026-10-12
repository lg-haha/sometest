package com.lg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @PackageName: com.lg
 * @ClassName: ApplicationStart
 * @Description:
 * @author: lg
 * @data: 2026/3/14 11:26
 */
@SpringBootApplication
@EnableFeignClients
public class ApplicationStart {
    public static void main(String[] args) {
        SpringApplication.run(ApplicationStart.class, args);
    }
}

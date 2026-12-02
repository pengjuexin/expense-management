/**
 * Spring Boot 启动入口，启动后端并加载应用组件。
 */
package com.crown.expense;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class FeikongApplication {
    /** 执行业务处理；关键参数：args。 */
    public static void main(String[] args) {
        SpringApplication.run(FeikongApplication.class, args);
    }
}

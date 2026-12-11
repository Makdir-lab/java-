package com.example.accountcs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 账户模块智能客服示例的应用入口。
 *
 * <p>以 Spring Boot REST API 形式对外提供智能客服与知识库检索能力；
 * 无需 Spring 容器的 CLI 演示入口见 {@code com.example.accountcs.cli.AccountCsDemo}。</p>
 */
@SpringBootApplication
public class AccountCsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AccountCsApplication.class, args);
    }
}

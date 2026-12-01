package com.gymsaas;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.gymsaas.**.mapper")
public class GymSaasApplication {

    public static void main(String[] args) {
        SpringApplication.run(GymSaasApplication.class, args);
    }
}

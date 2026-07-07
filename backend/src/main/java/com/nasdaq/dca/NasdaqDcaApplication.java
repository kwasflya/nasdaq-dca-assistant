package com.nasdaq.dca;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@MapperScan("com.nasdaq.dca.mapper")
@SpringBootApplication
public class NasdaqDcaApplication {

    public static void main(String[] args) {
        SpringApplication.run(NasdaqDcaApplication.class, args);
    }
}

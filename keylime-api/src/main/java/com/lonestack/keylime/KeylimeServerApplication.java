package com.lonestack.keylime;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan(basePackages = "com.lonestack.keylime.mapper")
public class KeylimeServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(KeylimeServerApplication.class, args);
    }

}

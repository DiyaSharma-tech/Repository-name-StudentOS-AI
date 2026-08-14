package com.studentos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StudentOsApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentOsApplication.class, args);
    }
}
package com.greencampus.weather;

import feign.Retryer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableFeignClients
public class MsWeatherApplication {
    // Retry : 2 tentatives au total en cas d'erreur réseau ou de timeout (appels GET)
    @Bean
    Retryer feignRetryer() {
        return new Retryer.Default(200, 500, 2);
    }

    public static void main(String[] args) {
        SpringApplication.run(MsWeatherApplication.class, args);
    }
}

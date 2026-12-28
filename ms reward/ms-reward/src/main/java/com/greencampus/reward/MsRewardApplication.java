package com.greencampus.reward;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MsRewardApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsRewardApplication.class, args);
	}

}

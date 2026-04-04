package com.example;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class SalonServiceApplication {

	public static void main(String[] args) {
                TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(SalonServiceApplication.class, args);
	}

}

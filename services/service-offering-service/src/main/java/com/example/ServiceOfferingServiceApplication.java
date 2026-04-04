package com.example;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class ServiceOfferingServiceApplication {

	public static void main(String[] args) {
                TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(ServiceOfferingServiceApplication.class, args);
	}

}

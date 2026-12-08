package com.netcom.helpdesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HelpdeskWebApplication {

	public static void main(String[] args) {
		SpringApplication.run(HelpdeskWebApplication.class, args);
	}

}

package com.codeWithBishwash.scan_and_dine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@SpringBootApplication
public class ScanAndDineApplication {

	public static void main(String[] args) {
		SpringApplication.run(ScanAndDineApplication.class, args);
	}

}

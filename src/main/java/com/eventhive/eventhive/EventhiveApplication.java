package com.eventhive.eventhive;

import com.eventhive.eventhive.service.FaqService;
import com.eventhive.eventhive.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class EventhiveApplication {

	public static void main(String[] args) {
		SpringApplication.run(EventhiveApplication.class, args);
	}

	// Seed a local admin account and default FAQ knowledge base on startup if missing
	@Bean
	CommandLineRunner initLocalData(UserService userService,
									FaqService faqService,
									@Value("${app.admin.email:}") String adminEmail,
									@Value("${app.admin.password:}") String adminPassword) {
		return args -> {
			userService.createAdminIfMissing(adminEmail, adminPassword);
			faqService.seedDefaultFaqsIfEmpty();
		};
	}
}

package com.coolspot.coolspot_backend;

import com.coolspot.coolspot_backend.entity.Admin;
import com.coolspot.coolspot_backend.repository.AdminRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@SpringBootApplication
public class CoolspotBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(CoolspotBackendApplication.class, args);
	}

	@Bean
	public RestTemplate restTemplate(RestTemplateBuilder builder) {
		return builder
				.connectTimeout(Duration.ofSeconds(20))
				.readTimeout(Duration.ofSeconds(20))
				.build();
	}

	@Bean
	public CommandLineRunner initAdmin(AdminRepository adminRepository, PasswordEncoder passwordEncoder) {
		return args -> {
			if (adminRepository.findByEmail("admin@coolspot.com").isEmpty()) {
				Admin admin = new Admin();
				admin.setAdminId(UUID.randomUUID().toString());
				admin.setEmail("admin@coolspot.com");
				admin.setPasswordHash(passwordEncoder.encode("admin1234"));
				admin.setCreatedAt(LocalDateTime.now());
				adminRepository.save(admin);
				System.out.println("초기 관리자 계정 생성됨: admin@coolspot.com / admin1234");
			}
		};
	}
}
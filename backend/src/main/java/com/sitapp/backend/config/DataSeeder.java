package com.sitapp.backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.sitapp.backend.model.entity.User;
import com.sitapp.backend.model.enums.RegistrationStatus;
import com.sitapp.backend.model.enums.UserRole;
import com.sitapp.backend.repository.UserRepository;

@Component
public class DataSeeder implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (userRepository.count() > 0) {
			return;
		}

		userRepository.save(createUser(
				"admin",
				"Admin",
				"SitApp",
				"0600000000",
				"admin@sitapp.local",
				"admin123",
				UserRole.SYSTEM_ADMIN,
				RegistrationStatus.APPROVED));

		userRepository.save(createUser(
				"ana",
				"Ana",
				"Petrovic",
				"0611111111",
				"ana@sitapp.local",
				"password123",
				UserRole.USER,
				RegistrationStatus.APPROVED));

		userRepository.save(createUser(
				"marko",
				"Marko",
				"Jovanovic",
				"0622222222",
				"marko@sitapp.local",
				"password123",
				UserRole.USER,
				RegistrationStatus.APPROVED));

		userRepository.save(createUser(
				"iva",
				"Iva",
				"Nikolic",
				"0633333333",
				"iva@sitapp.local",
				"password123",
				UserRole.USER,
				RegistrationStatus.APPROVED));
	}

	private User createUser(
			String username,
			String firstName,
			String lastName,
			String phone,
			String email,
			String rawPassword,
			UserRole role,
			RegistrationStatus status) {
		User user = new User();
		user.setUsername(username);
		user.setFirstName(firstName);
		user.setLastName(lastName);
		user.setPhone(phone);
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(rawPassword));
		user.setRole(role);
		user.setRegistrationStatus(status);
		user.setAbout("Hey there! I am using SitApp.");
		return user;
	}
}

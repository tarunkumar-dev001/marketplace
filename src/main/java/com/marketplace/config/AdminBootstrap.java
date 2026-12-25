package com.marketplace.config;

import com.marketplace.entity.User;
import com.marketplace.enums.Role;
import com.marketplace.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrap implements ApplicationRunner {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final boolean enabled;
	private final String adminEmail;
	private final String adminPassword;

	public AdminBootstrap(UserRepository userRepository, PasswordEncoder passwordEncoder,
			@Value("${MARKETPLACE_ADMIN_BOOTSTRAP_ENABLED:false}") boolean enabled,
			@Value("${MARKETPLACE_ADMIN_EMAIL:}") String adminEmail,
			@Value("${MARKETPLACE_ADMIN_PASSWORD:}") String adminPassword) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.enabled = enabled;
		this.adminEmail = adminEmail;
		this.adminPassword = adminPassword;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!enabled || userRepository.existsByRole(Role.ADMIN)) {
			return;
		}

		if (adminEmail == null || adminEmail.isBlank()) {
			throw new IllegalStateException("MARKETPLACE_ADMIN_EMAIL must be configured when admin bootstrap is enabled");
		}
		if (adminPassword == null || adminPassword.isBlank()) {
			throw new IllegalStateException("MARKETPLACE_ADMIN_PASSWORD must be configured when admin bootstrap is enabled");
		}

		String normalizedEmail = adminEmail.trim().toLowerCase(java.util.Locale.ROOT);
		if (userRepository.existsByEmail(normalizedEmail)) {
			User existing = userRepository.findByEmail(normalizedEmail).orElseThrow(
					() -> new IllegalStateException("MARKETPLACE_ADMIN_EMAIL is registered to an unknown user"));
			if (existing != null && existing.getRole() != Role.ADMIN) {
				throw new IllegalStateException("MARKETPLACE_ADMIN_EMAIL is registered to a non-admin user");
			}
		}

		User admin = new User(normalizedEmail, passwordEncoder.encode(adminPassword), Role.ADMIN, true);
		userRepository.save(admin);
	}
}

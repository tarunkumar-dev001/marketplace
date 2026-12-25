package com.marketplace.config;

import com.marketplace.entity.User;
import com.marketplace.enums.Role;
import com.marketplace.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdminBootstrapTests {

	private UserRepository userRepository;
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		passwordEncoder = mock(PasswordEncoder.class);
	}

	@Test
	void enabledBootstrapCreatesAdminWithEncodedPassword() {
		when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
		when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
		when(passwordEncoder.encode("bootstrap-secret")).thenReturn("encoded-secret");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
		AdminBootstrap bootstrap = new AdminBootstrap(userRepository, passwordEncoder, true,
				" Admin@Example.com ", "bootstrap-secret");

		bootstrap.run(null);

		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(captor.capture());
		User admin = captor.getValue();
		assertEquals("admin@example.com", admin.getEmail());
		assertEquals("encoded-secret", admin.getPasswordHash());
		assertEquals(Role.ADMIN, admin.getRole());
		assertTrue(admin.isActive());
	}

	@Test
	void disabledBootstrapCreatesNothing() {
		AdminBootstrap bootstrap = new AdminBootstrap(userRepository, passwordEncoder, false,
				"admin@example.com", "bootstrap-secret");

		bootstrap.run(null);

		verifyNoInteractions(userRepository, passwordEncoder);
	}

	@Test
	void existingAdminBlocksBootstrapWithoutPasswordEncodingOrMutation() {
		User existing = new User("existing@example.com", "existing-password-hash", Role.ADMIN, true);
		when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);
		AdminBootstrap bootstrap = new AdminBootstrap(userRepository, passwordEncoder, true,
				"new-admin@example.com", "new-bootstrap-secret");

		bootstrap.run(null);

		assertEquals("existing-password-hash", existing.getPasswordHash());
		verify(passwordEncoder, never()).encode(any());
		verify(userRepository, never()).save(any(User.class));
		verify(userRepository, never()).existsByEmail(any());
	}

	@Test
	void configuredEmailBelongingToNonAdminIsRejected() {
		User customer = new User("customer@example.com", "existing-password-hash", Role.CUSTOMER, true);
		when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
		when(userRepository.existsByEmail("customer@example.com")).thenReturn(true);
		when(userRepository.findByEmail("customer@example.com"))
				.thenReturn(java.util.Optional.of(customer));
		AdminBootstrap bootstrap = new AdminBootstrap(userRepository, passwordEncoder, true,
				"customer@example.com", "new-bootstrap-secret");

		IllegalStateException exception = assertThrows(IllegalStateException.class,
				() -> bootstrap.run(null));

		assertEquals("MARKETPLACE_ADMIN_EMAIL is registered to a non-admin user", exception.getMessage());
		verify(passwordEncoder, never()).encode(any());
		verify(userRepository, never()).save(any(User.class));
		assertEquals("existing-password-hash", customer.getPasswordHash());
	}
}

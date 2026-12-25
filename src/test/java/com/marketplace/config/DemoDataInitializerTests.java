package com.marketplace.config;

import com.marketplace.entity.User;
import com.marketplace.entity.CustomerOrder;
import com.marketplace.entity.Product;
import com.marketplace.entity.ProductReview;
import com.marketplace.entity.VendorProfile;
import com.marketplace.enums.FulfillmentStatus;
import com.marketplace.enums.OrderStatus;
import com.marketplace.enums.PaymentStatus;
import com.marketplace.enums.Role;
import com.marketplace.repository.CustomerOrderRepository;
import com.marketplace.repository.ProductRepository;
import com.marketplace.repository.ProductReviewRepository;
import com.marketplace.repository.UserRepository;
import com.marketplace.repository.VendorProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class DemoDataInitializerTests {

	private UserRepository userRepository;
	private PasswordEncoder passwordEncoder;
	private DemoProperties properties;
	private DemoDataInitializer initializer;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		passwordEncoder = mock(PasswordEncoder.class);
		properties = new DemoProperties();
		properties.setAdminEmail("ADMIN@Example.com");
		properties.setVendorEmail("VENDOR@Example.com");
		properties.setCustomerEmail("CUSTOMER@Example.com");
		properties.setAdminPassword("admin-test-password");
		properties.setVendorPassword("vendor-test-password");
		properties.setCustomerPassword("customer-test-password");
		initializer = new DemoDataInitializer(userRepository, passwordEncoder, properties);
	}

	@Test
	void activeOnlyForLocalAndDemoProfiles() {
		Profile profile = DemoDataInitializer.class.getAnnotation(Profile.class);

		assertEquals(1, profile.value().length);
		assertEquals("demo", profile.value()[0]);
	}

	@Test
	void credentialPropertiesHaveNoSourceDefaults() {
		DemoProperties unconfigured = new DemoProperties();

		assertEquals(null, unconfigured.getAdminEmail());
		assertEquals(null, unconfigured.getAdminPassword());
		assertEquals(null, unconfigured.getVendorEmail());
		assertEquals(null, unconfigured.getVendorPassword());
		assertEquals(null, unconfigured.getCustomerEmail());
		assertEquals(null, unconfigured.getCustomerPassword());
	}

	@Test
	void createsMissingUsersWithCanonicalEmailsAndEncodedPasswords() {
		when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
		when(passwordEncoder.encode(anyString())).thenAnswer(invocation -> "bcrypt:" + invocation.getArgument(0));
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		initializer.run(null);

		verify(passwordEncoder).encode(properties.getAdminPassword());
		verify(passwordEncoder).encode(properties.getVendorPassword());
		verify(passwordEncoder).encode(properties.getCustomerPassword());
		org.mockito.ArgumentCaptor<User> captor = org.mockito.ArgumentCaptor.forClass(User.class);
		verify(userRepository, org.mockito.Mockito.times(3)).save(captor.capture());
		assertEquals("admin@example.com", captor.getAllValues().get(0).getEmail());
		assertEquals("vendor@example.com", captor.getAllValues().get(1).getEmail());
		assertEquals("customer@example.com", captor.getAllValues().get(2).getEmail());
		assertEquals(Role.ADMIN, captor.getAllValues().get(0).getRole());
		assertEquals(Role.VENDOR, captor.getAllValues().get(1).getRole());
		assertEquals(Role.CUSTOMER, captor.getAllValues().get(2).getRole());
	}

	@Test
	void repeatInitializationNeverMutatesExistingPassword() {
		User existing = new User("admin@example.com", "$2a$existing-byte-for-byte", Role.ADMIN, true);
		String existingHash = existing.getPasswordHash();
		when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(existing));
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.empty());
		when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.empty());
		when(passwordEncoder.encode(anyString())).thenReturn("new-hash");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		initializer.run(null);

		assertEquals(existingHash, existing.getPasswordHash());
		verify(passwordEncoder, never()).encode(properties.getAdminPassword());
		verify(passwordEncoder).encode(properties.getVendorPassword());
		verify(passwordEncoder).encode(properties.getCustomerPassword());
	}

	@Test
	void existingInactiveUsersRemainInactiveUnlessActivationPolicyIsEnabled() {
		User existing = new User("admin@example.com", "existing", Role.ADMIN, false);
		when(userRepository.findByEmail(anyString())).thenAnswer(invocation -> invocation.getArgument(0).equals("admin@example.com")
				? Optional.of(existing) : Optional.empty());
		when(passwordEncoder.encode(anyString())).thenReturn("new-hash");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		initializer.run(null);

		assertEquals(false, existing.isActive());

		properties.setActivateExistingUsers(true);
		initializer.run(null);
		assertEquals(true, existing.isActive());
		verify(userRepository).save(existing);
	}

	@Test
	void missingCredentialConfigurationFailsSafely() {
		properties.setAdminPassword(" ");

		assertThrows(IllegalStateException.class, () -> initializer.run(null));
		verifyNoMoreInteractions(userRepository);
	}

	@Test
	void seedsOrdersForEveryDemoCustomerAcrossAllDemoVendorsAndCreatesApprovedReviews() {
		properties.setExtraVendors(9);
		properties.setExtraCustomers(19);
		Map<String, User> users = new HashMap<>();
		users.put("admin@example.com", demoUser(1L, Role.ADMIN));
		users.put("vendor@example.com", demoUser(2L, Role.VENDOR));
		for (int alias = 2; alias <= 10; alias++) {
			users.put(DemoCatalog.deriveEmail("vendor@example.com", alias), demoUser(alias + 1L, Role.VENDOR));
		}
		users.put("customer@example.com", demoUser(12L, Role.CUSTOMER));
		for (int alias = 3; alias <= 21; alias++) {
			users.put(DemoCatalog.deriveEmail("customer@example.com", alias),
					demoUser(alias + 10L, Role.CUSTOMER));
		}
		when(userRepository.findByEmail(anyString()))
				.thenAnswer(invocation -> Optional.ofNullable(users.get(invocation.getArgument(0))));

		ProductRepository productRepository = mock(ProductRepository.class);
		when(productRepository.findByNameAndVendorId(anyString(), org.mockito.ArgumentMatchers.anyLong()))
				.thenReturn(null);
		when(productRepository.save(any(Product.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		CustomerOrderRepository customerOrderRepository = mock(CustomerOrderRepository.class);
		when(customerOrderRepository.existsByCustomerId(org.mockito.ArgumentMatchers.anyLong())).thenReturn(false);
		List<CustomerOrder> savedOrders = new ArrayList<>();
		when(customerOrderRepository.save(any(CustomerOrder.class))).thenAnswer(invocation -> {
			CustomerOrder order = invocation.getArgument(0);
			savedOrders.add(order);
			return order;
		});
		when(customerOrderRepository.findByCustomerId(anyLong(), any(Pageable.class))).thenAnswer(invocation -> {
			Long customerId = invocation.getArgument(0);
			Pageable pageable = invocation.getArgument(1);
			List<CustomerOrder> customerOrders = savedOrders.stream()
					.filter(order -> order.getCustomer().getId().equals(customerId)).toList();
			return new PageImpl<>(customerOrders, pageable, customerOrders.size());
		});
		when(customerOrderRepository.findByCustomerIdAndIdInWithItems(anyLong(), anyList())).thenAnswer(invocation -> {
			Long customerId = invocation.getArgument(0);
			return savedOrders.stream()
					.filter(order -> order.getCustomer().getId().equals(customerId)).toList();
		});
		VendorProfileRepository vendorProfileRepository = mock(VendorProfileRepository.class);
		when(vendorProfileRepository.findByVendorId(anyLong())).thenReturn(Optional.empty());
		when(vendorProfileRepository.save(any(VendorProfile.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		ProductReviewRepository productReviewRepository = mock(ProductReviewRepository.class);
		when(productReviewRepository.existsByCustomerIdAndProductIdAndOrderId(any(), any(), any())).thenReturn(false);
		List<ProductReview> savedReviews = new ArrayList<>();
		when(productReviewRepository.save(any(ProductReview.class))).thenAnswer(invocation -> {
			ProductReview review = invocation.getArgument(0);
			savedReviews.add(review);
			return review;
		});

		DemoDataInitializer demoInitializer = new DemoDataInitializer(userRepository, vendorProfileRepository,
				productRepository, customerOrderRepository, productReviewRepository, passwordEncoder, properties);
		demoInitializer.run(null);

		verify(customerOrderRepository, org.mockito.Mockito.times(20)).save(any(CustomerOrder.class));
		assertEquals(20, savedOrders.size());
		for (int i = 0; i < savedOrders.size(); i++) {
			CustomerOrder order = savedOrders.get(i);
			switch (i % 4) {
				case 0 -> {
					assertEquals(OrderStatus.PLACED, order.getStatus());
					assertEquals(FulfillmentStatus.PLACED, order.getItems().get(0).getFulfillmentStatus());
					assertEquals(PaymentStatus.PENDING, order.getPaymentStatus());
				}
				case 1 -> {
					assertEquals(OrderStatus.PLACED, order.getStatus());
					assertEquals(FulfillmentStatus.SHIPPED, order.getItems().get(0).getFulfillmentStatus());
					assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
				}
				case 2 -> {
					assertEquals(OrderStatus.FULFILLED, order.getStatus());
					assertEquals(FulfillmentStatus.DELIVERED, order.getItems().get(0).getFulfillmentStatus());
					assertEquals(PaymentStatus.PAID, order.getPaymentStatus());
				}
				case 3 -> {
					assertEquals(OrderStatus.CANCELLED, order.getStatus());
					assertEquals(FulfillmentStatus.CANCELLED, order.getItems().get(0).getFulfillmentStatus());
					assertEquals(PaymentStatus.PENDING, order.getPaymentStatus());
				}
			}
		}
		assertEquals(10, savedOrders.stream().flatMap(order -> order.getItems().stream())
				.map(item -> item.getVendor().getId()).distinct().count());
		verify(vendorProfileRepository, org.mockito.Mockito.times(10)).save(any(VendorProfile.class));
		assertEquals(10, savedReviews.size());
		assertTrue(savedReviews.stream().allMatch(review -> review.getStatus().equals("APPROVED")));
	}

	private User demoUser(long id, Role role) {
		User user = mock(User.class);
		when(user.getId()).thenReturn(id);
		when(user.getEmail()).thenReturn("demo-" + id + "@example.test");
		when(user.getRole()).thenReturn(role);
		when(user.isActive()).thenReturn(true);
		return user;
	}
}

package com.marketplace.config;

import com.marketplace.entity.Product;
import com.marketplace.entity.User;
import com.marketplace.entity.VendorProfile;
import com.marketplace.enums.Role;
import com.marketplace.enums.VendorStatus;
import com.marketplace.repository.ProductRepository;
import com.marketplace.repository.UserRepository;
import com.marketplace.repository.VendorProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DemoProductInitializerTests {

	private UserRepository userRepository;
	private VendorProfileRepository vendorProfileRepository;
	private ProductRepository productRepository;
	private DemoProperties properties;

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		vendorProfileRepository = mock(VendorProfileRepository.class);
		productRepository = mock(ProductRepository.class);
		properties = new DemoProperties();
		properties.setVendorEmail("vendor@example.com");
	}

	@Test
	void enabledSeedingCreatesThirtyValidUniqueProducts() {
		User vendor = approvedVendor();
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.of(vendor));
		when(vendorProfileRepository.findByVendorId(42L)).thenReturn(Optional.of(approvedProfile(vendor)));

		initializer(true).run(null);

		ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
		verify(productRepository, times(30)).save(captor.capture());
		List<Product> products = captor.getAllValues();
		Set<String> names = new HashSet<>();
		Set<String> imageUrls = new HashSet<>();
		for (Product product : products) {
			assertNotNull(product.getName());
			assertNotNull(product.getDescription());
			assertNotNull(product.getPrice());
			assertTrue(product.getPrice().compareTo(BigDecimal.ZERO) > 0);
			assertNotNull(product.getStockQuantity());
			assertTrue(product.getStockQuantity() > 0);
			assertNotNull(product.getCategory());
			assertTrue(List.of("Electronics", "Fashion", "Home & Kitchen", "Sports", "Beauty")
					.contains(product.getCategory()));
			assertTrue(product.isActive());
			assertNotNull(product.getImageUrl());
			assertTrue(product.getImageUrl().startsWith("https://images.unsplash.com/"));
			assertFalse(product.getImageUrl().contains("picsum.photos"));
			names.add(product.getName());
			imageUrls.add(product.getImageUrl());
		}
		assertEquals(30, names.size());
		assertEquals(30, imageUrls.size());
	}

	@Test
	void existingProductsReceiveOnlyImageCorrections() {
		User vendor = approvedVendor();
		List<String> names = List.of(
				"Aurora Wireless Headphones", "Essential Smart Watch", "Nordic Cotton Throw",
				"BrewCraft Pour-Over Set", "Traverse Everyday Backpack", "Studio Ceramic Mug",
				"Momentum Yoga Mat", "Urban Stainless Bottle", "Calm Botanical Diffuser");
		for (String name : names) {
			Product existing = new Product(name, "Original description", new BigDecimal("1234.00"), 17, "Test", true, vendor);
			existing.setImageUrl("https://picsum.photos/seed/old/640/480");
			when(productRepository.findByNameAndVendorId(name, 42L)).thenReturn(existing);
		}
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.of(vendor));
		when(vendorProfileRepository.findByVendorId(42L)).thenReturn(Optional.of(approvedProfile(vendor)));

		initializer(true).run(null);

		verify(productRepository, times(30)).save(any(Product.class));
		for (String name : names) {
			Product existing = productRepository.findByNameAndVendorId(name, 42L);
			assertTrue(existing.getImageUrl().startsWith("https://images.unsplash.com/"));
			assertEquals(new BigDecimal("1234.00"), existing.getPrice());
			assertEquals(17, existing.getStockQuantity());
			assertTrue(existing.isActive());
		}
	}

	@Test
	void missingCatalogProductsAreInserted() {
		User vendor = approvedVendor();
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.of(vendor));
		when(vendorProfileRepository.findByVendorId(42L)).thenReturn(Optional.of(approvedProfile(vendor)));

		initializer(true).run(null);

		verify(productRepository, times(30)).save(any(Product.class));
	}

	@Test
	void repeatedExecutionDoesNotCreateDuplicates() {
		User vendor = approvedVendor();
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.of(vendor));
		when(vendorProfileRepository.findByVendorId(42L)).thenReturn(Optional.of(approvedProfile(vendor)));
		Map<String, Product> products = new HashMap<>();
		when(productRepository.findByNameAndVendorId(any(), eq(42L)))
				.thenAnswer(invocation -> products.get(invocation.getArgument(0)));
		when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
			Product product = invocation.getArgument(0);
			products.put(product.getName(), product);
			return product;
		});
		DemoProductInitializer initializer = initializer(true);

		initializer.run(null);
		initializer.run(null);

		verify(productRepository, times(60)).findByNameAndVendorId(any(), eq(42L));
		verify(productRepository, times(30)).save(any(Product.class));
	}

	@Test
	void disabledSeedingDoesNothing() {
		initializer(false).run(null);

		verifyNoInteractions(userRepository, vendorProfileRepository, productRepository);
	}

	@Test
	void missingVendorStopsSeeding() {
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.empty());

		initializer(true).run(null);

		verifyNoInteractions(vendorProfileRepository, productRepository);
	}

	@Test
	void unapprovedVendorCannotReceiveProducts() {
		User vendor = vendor(42L, true, Role.VENDOR, VendorStatus.PENDING);
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.of(vendor));

		initializer(true).run(null);

		verify(vendorProfileRepository, never()).findByVendorId(any());
		verifyNoInteractions(productRepository);
	}

	@Test
	void unapprovedVendorProfileCannotReceiveProducts() {
		User vendor = approvedVendor();
		VendorProfile profile = new VendorProfile(vendor, "Fresh Market");
		profile.setStatus(VendorStatus.PENDING);
		when(userRepository.findByEmail("vendor@example.com")).thenReturn(Optional.of(vendor));
		when(vendorProfileRepository.findByVendorId(42L)).thenReturn(Optional.of(profile));

		initializer(true).run(null);

		verifyNoInteractions(productRepository);
	}

	private DemoProductInitializer initializer(boolean enabled) {
		return new DemoProductInitializer(userRepository, vendorProfileRepository, productRepository, properties, enabled);
	}

	private User approvedVendor() {
		return vendor(42L, true, Role.VENDOR, VendorStatus.APPROVED);
	}

	private User vendor(long id, boolean active, Role role, VendorStatus status) {
		User vendor = mock(User.class);
		when(vendor.getId()).thenReturn(id);
		when(vendor.getRole()).thenReturn(role);
		when(vendor.isActive()).thenReturn(active);
		when(vendor.getVendorStatus()).thenReturn(status);
		return vendor;
	}

	private VendorProfile approvedProfile(User vendor) {
		VendorProfile profile = new VendorProfile(vendor, "Fresh Market");
		profile.setStatus(VendorStatus.APPROVED);
		return profile;
	}
}

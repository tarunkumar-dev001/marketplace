package com.marketplace.config;

import com.marketplace.entity.Product;
import com.marketplace.entity.User;
import com.marketplace.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DemoCatalogTests {

	@Test
	void repairsPreviouslySeededRandomProductImages() {
		User vendor = mock(User.class);
		when(vendor.getId()).thenReturn(7L);
		Product existing = new Product("Essential Electronics Item 1", "Demo product",
				new BigDecimal("299.00"), 10, "Electronics", true, vendor);
		existing.setImageUrl("https://picsum.photos/seed/old-image/640/480");

		ProductRepository productRepository = mock(ProductRepository.class);
		when(productRepository.findByNameAndVendorId(anyString(), anyLong())).thenReturn(null);
		when(productRepository.findByNameAndVendorId("Essential Electronics Item 1", 7L)).thenReturn(existing);
		when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

		DemoCatalog.seedProducts(List.of(vendor), productRepository);

		assertTrue(existing.getImageUrl().startsWith("https://images.unsplash.com/"));
		ArgumentCaptor<Product> savedProducts = ArgumentCaptor.forClass(Product.class);
		verify(productRepository, times(60)).save(savedProducts.capture());
		assertTrue(savedProducts.getAllValues().stream()
				.allMatch(product -> product.getImageUrl().startsWith("https://images.unsplash.com/")));
	}

	@Test
	void returnsProductsDistributedAcrossEveryDemoVendor() {
		List<User> vendors = java.util.stream.LongStream.rangeClosed(1, 10)
				.mapToObj(id -> {
					User vendor = mock(User.class);
					when(vendor.getId()).thenReturn(id);
					return vendor;
				})
				.toList();
		ProductRepository productRepository = mock(ProductRepository.class);
		when(productRepository.findByNameAndVendorId(anyString(), anyLong())).thenReturn(null);
		when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

		List<Product> products = DemoCatalog.seedProducts(vendors, productRepository);
		Map<Long, Long> productsPerVendor = products.stream()
				.collect(Collectors.groupingBy(product -> product.getVendor().getId(), Collectors.counting()));

		assertEquals(60, products.size());
		assertEquals(10, productsPerVendor.size());
		assertTrue(productsPerVendor.values().stream().allMatch(count -> count == 6));
	}
}

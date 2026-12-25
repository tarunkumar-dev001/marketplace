package com.marketplace.config;

import com.marketplace.entity.Product;
import com.marketplace.entity.User;
import com.marketplace.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class DemoCatalog {
	private static final String[] CATEGORIES = {"Electronics", "Fashion", "Home & Kitchen", "Books", "Sports", "Beauty",
			"Groceries", "Toys", "Automotive", "Health", "Jewelry", "Pet Supplies"};
	private static final String[] PREFIXES = {"Essential", "Premium", "Classic", "Urban", "Smart", "Everyday"};
	private static final Map<String, List<String>> CATEGORY_IMAGE_IDS = Map.ofEntries(
			Map.entry("Electronics", List.of(
					"photo-1505740420928-5e560c06d30e",
					"photo-1523275335684-37898b6baf30",
					"photo-1496181133206-80ce9b88a853",
					"photo-1511707171634-5f897ff02aa9",
					"photo-1608043152269-423dbba4e7e1")),
			Map.entry("Fashion", List.of(
					"photo-1553062407-98eeb64c6a62",
					"photo-1521572163474-6864f9cf17ab",
					"photo-1595777457583-95e059d581b8",
					"photo-1542291026-7eec264c27ff",
					"photo-1511499767150-a48a237f0083")),
			Map.entry("Home & Kitchen", List.of(
					"photo-1584100936595-c0654b55a2e2",
					"photo-1495474472287-4d71bcdd2085",
					"photo-1514228742587-6b1558fcca3d",
					"photo-1631049307264-da0ec9d70304",
					"photo-1507473885765-e6ed057f782c")),
			Map.entry("Books", List.of("photo-1544947950-fa07a98d237f")),
			Map.entry("Sports", List.of(
					"photo-1601925260368-ae2f83cf8b7f",
					"photo-1602143407151-7111542de6e8",
					"photo-1583454110551-21f2fa2afe61",
					"photo-1460353581641-37baddab0fa2",
					"photo-1546519638-68e109498ffc")),
			Map.entry("Beauty", List.of(
					"photo-1556228578-8c89e6adf883",
					"photo-1596462502278-27bfdc403348",
					"photo-1556229010-6c3f2c9ca5f8",
					"photo-1541643600914-78b084683601",
					"photo-1603006905003-be475563bc59")),
			Map.entry("Groceries", List.of("photo-1542838132-92c53300491e")),
			Map.entry("Toys", List.of("photo-1566576912321-d58ddd7a6088")),
			Map.entry("Automotive", List.of("photo-1492144534655-ae79c964c9d7")),
			Map.entry("Health", List.of("photo-1576091160399-112ba8d25d1d")),
			Map.entry("Jewelry", List.of("photo-1515562141207-7a88fb7ce338")),
			Map.entry("Pet Supplies", List.of("photo-1583337130417-3346a1be7dee")),
			Map.entry("Stationery", List.of("photo-1544947950-fa07a98d237f")));

	private DemoCatalog() {}

	public static String deriveEmail(String email, int number) {
		int at = email.indexOf('@');
		if (at <= 0 || at == email.length() - 1) {
			throw new IllegalArgumentException("Invalid demo email");
		}
		return email.substring(0, at) + "+" + number + email.substring(at);
	}

	public static String imageUrlForCategory(String category, int variant) {
		List<String> imageIds = CATEGORY_IMAGE_IDS.get(category);
		if (imageIds == null) {
			throw new IllegalArgumentException("Unsupported demo product category");
		}
		String imageId = imageIds.get(Math.floorMod(variant, imageIds.size()));
		return "https://images.unsplash.com/" + imageId + "?auto=format&fit=crop&w=640&h=480&q=85";
	}

	public static List<Product> seedProducts(List<User> vendors, ProductRepository repository) {
		List<Product> seededProducts = new ArrayList<>();
		for (int i = 0; i < 60; i++) {
			int categoryIndex = i % CATEGORIES.length;
			int variant = i / CATEGORIES.length;
			String category = CATEGORIES[categoryIndex];
			String name = PREFIXES[variant] + " " + category + " Item " + (categoryIndex + 1);
			User vendor = vendors.get(i % vendors.size());
			String imageUrl = imageUrlForCategory(category, variant);
			Product existing = repository.findByNameAndVendorId(name, vendor.getId());
			if (existing != null) {
				if (!imageUrl.equals(existing.getImageUrl())) {
					existing.setImageUrl(imageUrl);
					existing = repository.save(existing);
				}
				seededProducts.add(existing);
				continue;
			}
			Product product = new Product(name, "A carefully selected marketplace product from " + category + ".", 
					BigDecimal.valueOf(299 + (i % 12) * 250L).setScale(2), 10 + i % 30, category, true, vendor);
			product.setImageUrl(imageUrl);
			seededProducts.add(repository.save(product));
		}
		return List.copyOf(seededProducts);
	}
}

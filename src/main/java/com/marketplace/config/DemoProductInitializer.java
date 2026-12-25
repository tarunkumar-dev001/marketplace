package com.marketplace.config;

import com.marketplace.entity.Product;
import com.marketplace.entity.User;
import com.marketplace.enums.Role;
import com.marketplace.enums.VendorStatus;
import com.marketplace.repository.ProductRepository;
import com.marketplace.repository.UserRepository;
import com.marketplace.repository.VendorProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;

@Component
public class DemoProductInitializer implements ApplicationRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(DemoProductInitializer.class);

	private final UserRepository userRepository;
	private final VendorProfileRepository vendorProfileRepository;
	private final ProductRepository productRepository;
	private final DemoProperties properties;
	private final boolean enabled;

	public DemoProductInitializer(UserRepository userRepository,
			VendorProfileRepository vendorProfileRepository, ProductRepository productRepository,
			DemoProperties properties,
			@Value("${marketplace.demo.product-seeding-enabled:false}") boolean enabled) {
		this.userRepository = userRepository;
		this.vendorProfileRepository = vendorProfileRepository;
		this.productRepository = productRepository;
		this.properties = properties;
		this.enabled = enabled;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!enabled) {
			return;
		}

		if (properties.getVendorEmail() == null || properties.getVendorEmail().isBlank()) {
			LOGGER.warn("Demo product seeding skipped: marketplace.demo.vendor-email is not configured");
			return;
		}

		String vendorEmail = properties.getVendorEmail().trim().toLowerCase(Locale.ROOT);
		User vendor = userRepository.findByEmail(vendorEmail).orElse(null);
		if (!eligible(vendor)) {
			LOGGER.warn("Demo product seeding skipped: no active, approved demo vendor found for {}", vendorEmail);
			return;
		}

		boolean profileApproved = vendorProfileRepository.findByVendorId(vendor.getId())
				.map(profile -> profile.getStatus() == VendorStatus.APPROVED)
				.orElse(false);
		if (!profileApproved) {
			LOGGER.warn("Demo product seeding skipped: demo vendor has no approved vendor profile for {}", vendorEmail);
			return;
		}

		seed(vendor);
	}

	private boolean eligible(User vendor) {
		return vendor != null && vendor.isActive() && vendor.getRole() == Role.VENDOR
				&& vendor.getVendorStatus() == VendorStatus.APPROVED && vendor.getId() != null;
	}

	private void seed(User vendor) {
		int inserted = 0;
		int imagesUpdated = 0;
		for (DemoProduct item : DEMO_PRODUCTS) {
			Product product = productRepository.findByNameAndVendorId(item.name(), vendor.getId());
			if (product == null) {
				Product newProduct = new Product(item.name(), item.description(), item.price(),
						item.stockQuantity(), item.category(), true, vendor);
				newProduct.setImageUrl(item.imageUrl());
				productRepository.save(newProduct);
				inserted++;
			} else if (item.existingCatalogProduct() && !Objects.equals(product.getImageUrl(), item.imageUrl())) {
				product.setImageUrl(item.imageUrl());
				productRepository.save(product);
				imagesUpdated++;
			}
		}
		LOGGER.info("Demo product seeding complete for {} catalog items: {} inserted, {} images updated",
				catalogItems(), inserted, imagesUpdated);
	}

	private int catalogItems() {
		return DEMO_PRODUCTS.length;
	}

	private static final DemoProduct[] DEMO_PRODUCTS = {
			new DemoProduct("Aurora Wireless Headphones", "Immersive wireless headphones with active noise cancellation and all-day comfort.", new BigDecimal("4999.00"), 25, "Electronics", "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Essential Smart Watch", "A slim fitness watch with notifications, activity tracking, and long battery life.", new BigDecimal("3499.00"), 20, "Electronics", "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Nordic Cotton Throw", "Soft woven cotton throw with a timeless geometric pattern for living rooms and bedrooms.", new BigDecimal("1299.00"), 35, "Home & Kitchen", "https://images.unsplash.com/photo-1584100936595-c0654b55a2e2?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("BrewCraft Pour-Over Set", "Reusable glass pour-over coffee set with a stainless-steel filter.", new BigDecimal("899.00"), 40, "Home & Kitchen", "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Traverse Everyday Backpack", "Water-resistant 20-litre backpack with a padded laptop compartment.", new BigDecimal("1899.00"), 30, "Fashion", "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Studio Ceramic Mug", "Hand-finished ceramic mug designed for coffee, tea, or a favourite hot drink.", new BigDecimal("549.00"), 50, "Home & Kitchen", "https://images.unsplash.com/photo-1514228742587-6b1558fcca3d?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Momentum Yoga Mat", "Supportive non-slip exercise mat with a comfortable textured surface.", new BigDecimal("999.00"), 45, "Sports", "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Urban Stainless Bottle", "Double-wall insulated stainless-steel bottle that keeps drinks cold or hot.", new BigDecimal("749.00"), 60, "Sports", "https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Calm Botanical Diffuser", "Compact aroma diffuser with a botanical-inspired blend for quiet spaces.", new BigDecimal("1199.00"), 25, "Beauty", "https://images.unsplash.com/photo-1603006905003-be475563bc59?auto=format&fit=crop&w=640&h=480&q=85", true),
			new DemoProduct("Vertex Ultrabook Laptop", "A lightweight 14-inch laptop with a vivid display and all-day battery life.", new BigDecimal("62999.00"), 15, "Electronics", "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Pulse 5G Smartphone", "A responsive 5G smartphone with a sharp camera and long-lasting battery.", new BigDecimal("24999.00"), 18, "Electronics", "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Echo Wireless Earbuds", "Pocket-sized wireless earbuds with clear sound and touch controls.", new BigDecimal("2999.00"), 35, "Electronics", "https://images.unsplash.com/photo-1572569511254-d8f925fe2cbb?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Horizon Mechanical Keyboard", "Compact mechanical keyboard with tactile switches and adjustable backlight.", new BigDecimal("4499.00"), 22, "Electronics", "https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Classic Cotton Crew Tee", "Soft regular-fit cotton crew-neck tee for everyday wear.", new BigDecimal("799.00"), 55, "Fashion", "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Aster Linen Midi Dress", "Breathable linen-blend midi dress with a flattering relaxed silhouette.", new BigDecimal("2499.00"), 24, "Fashion", "https://images.unsplash.com/photo-1595777457583-95e059d581b8?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Stride Everyday Sneakers", "Lightweight everyday sneakers with cushioned soles and breathable uppers.", new BigDecimal("3199.00"), 32, "Fashion", "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Solstice Polarized Sunglasses", "Lightweight polarized sunglasses with UV protection and a timeless frame.", new BigDecimal("1499.00"), 28, "Fashion", "https://images.unsplash.com/photo-1511499767150-a48a237f0083?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Harbor Linen Bedding Set", "Soft linen-blend duvet cover set with pillowcases for a restful bedroom.", new BigDecimal("3999.00"), 20, "Home & Kitchen", "https://images.unsplash.com/photo-1631049307264-da0ec9d70304?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Ember Ceramic Cookware Set", "Three-piece ceramic-coated cookware set for everyday home cooking.", new BigDecimal("4599.00"), 18, "Home & Kitchen", "https://images.unsplash.com/photo-1556911220-bff31c812dba?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Luma Table Lamp", "Minimal table lamp with a warm LED bulb and compact metal base.", new BigDecimal("1799.00"), 26, "Home & Kitchen", "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Evergreen Storage Basket", "Woven storage basket with side handles for blankets and household essentials.", new BigDecimal("1099.00"), 40, "Home & Kitchen", "https://images.unsplash.com/photo-1586023492125-27b2c045efd7?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Atlas Adjustable Dumbbells", "Pair of adjustable dumbbells for progressive strength workouts at home.", new BigDecimal("5999.00"), 14, "Sports", "https://images.unsplash.com/photo-1583454110551-21f2fa2afe61?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Velocity Training Sneakers", "Cushioned training shoes built for gym sessions and everyday cardio.", new BigDecimal("3499.00"), 30, "Sports", "https://images.unsplash.com/photo-1460353581641-37baddab0fa2?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Court Classic Basketball", "Durable indoor-outdoor basketball with a textured grip surface.", new BigDecimal("1299.00"), 38, "Sports", "https://images.unsplash.com/photo-1546519638-68e109498ffc?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Summit Resistance Bands Set", "Five resistance bands with carry pouch for strength and mobility training.", new BigDecimal("899.00"), 45, "Sports", "https://images.unsplash.com/photo-1598289431512-b97b0917affc?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Rosewater Hydrating Serum", "Lightweight daily serum with rosewater-inspired hydration for all skin types.", new BigDecimal("1599.00"), 34, "Beauty", "https://images.unsplash.com/photo-1556228578-8c89e6adf883?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Velvet Matte Lip Color", "Creamy matte lip color in a versatile berry shade with smooth coverage.", new BigDecimal("999.00"), 42, "Beauty", "https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Botanical Face Cleansing Balm", "Nourishing cleansing balm that gently removes makeup and daily impurities.", new BigDecimal("1299.00"), 36, "Beauty", "https://images.unsplash.com/photo-1556229010-6c3f2c9ca5f8?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Amber Noir Eau de Parfum", "Warm eau de parfum with amber, soft woods, and a subtle floral finish.", new BigDecimal("2799.00"), 23, "Beauty", "https://images.unsplash.com/photo-1541643600914-78b084683601?auto=format&fit=crop&w=640&h=480&q=85", false),
			new DemoProduct("Studio Bluetooth Speaker", "Portable Bluetooth speaker with rich sound and water-resistant construction.", new BigDecimal("3499.00"), 27, "Electronics", "https://images.unsplash.com/photo-1608043152269-423dbba4e7e1?auto=format&fit=crop&w=640&h=480&q=85", false)
	};

	private record DemoProduct(String name, String description, BigDecimal price, int stockQuantity, String category,
			String imageUrl, boolean existingCatalogProduct) { }
}

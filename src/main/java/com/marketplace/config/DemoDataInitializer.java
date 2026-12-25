package com.marketplace.config;

import com.marketplace.entity.User;
import com.marketplace.enums.Role;
import com.marketplace.entity.CustomerOrder;
import com.marketplace.entity.OrderItem;
import com.marketplace.entity.Product;
import com.marketplace.entity.ProductReview;
import com.marketplace.entity.VendorProfile;
import com.marketplace.enums.OrderStatus;
import com.marketplace.enums.FulfillmentStatus;
import com.marketplace.enums.PaymentMethod;
import com.marketplace.enums.VendorStatus;
import com.marketplace.repository.CustomerOrderRepository;
import com.marketplace.repository.ProductRepository;
import com.marketplace.repository.ProductReviewRepository;
import com.marketplace.repository.UserRepository;
import com.marketplace.repository.VendorProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
@Profile("demo")
public class DemoDataInitializer implements ApplicationRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataInitializer.class);

	private final UserRepository userRepository;
	private final VendorProfileRepository vendorProfileRepository;
	private final ProductRepository productRepository;
	private final CustomerOrderRepository customerOrderRepository;
	private final ProductReviewRepository productReviewRepository;
	private final PasswordEncoder passwordEncoder;
	private final DemoProperties properties;

	public DemoDataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
			DemoProperties properties) {
		this(userRepository, null, null, null, null, passwordEncoder, properties);
	}

	public DemoDataInitializer(UserRepository userRepository, ProductRepository productRepository,
			CustomerOrderRepository customerOrderRepository, PasswordEncoder passwordEncoder,
			DemoProperties properties) {
		this(userRepository, null, productRepository, customerOrderRepository, null, passwordEncoder, properties);
	}

	@Autowired
	public DemoDataInitializer(UserRepository userRepository, VendorProfileRepository vendorProfileRepository,
			ProductRepository productRepository, CustomerOrderRepository customerOrderRepository,
			ProductReviewRepository productReviewRepository, PasswordEncoder passwordEncoder, DemoProperties properties) {
		this.userRepository = userRepository;
		this.vendorProfileRepository = vendorProfileRepository;
		this.productRepository = productRepository;
		this.customerOrderRepository = customerOrderRepository;
		this.productReviewRepository = productReviewRepository;
		this.passwordEncoder = passwordEncoder;
		this.properties = properties;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		int created = 0;
		created += ensureUser(properties.getAdminEmail(), properties.getAdminPassword(), Role.ADMIN) ? 1 : 0;
		created += ensureUser(properties.getVendorEmail(), properties.getVendorPassword(), Role.VENDOR) ? 1 : 0;
		created += ensureUser(properties.getCustomerEmail(), properties.getCustomerPassword(), Role.CUSTOMER) ? 1 : 0;
		if (productRepository != null) {
			for (int i = 2; i < properties.getExtraVendors() + 2; i++) {
				created += ensureUser(DemoCatalog.deriveEmail(properties.getVendorEmail(), i),
						properties.getVendorPassword(), Role.VENDOR) ? 1 : 0;
			}
			for (int i = 3; i < properties.getExtraCustomers() + 3; i++) {
				created += ensureUser(DemoCatalog.deriveEmail(properties.getCustomerEmail(), i),
						properties.getCustomerPassword(), Role.CUSTOMER) ? 1 : 0;
			}
		}
		ensureDemoCatalogAndOrder();
		int expectedUsers = 3;
		if (productRepository != null) {
			expectedUsers += Math.max(0, properties.getExtraVendors()) + Math.max(0, properties.getExtraCustomers());
		}
		LOGGER.info("Demo user initialization complete: {} created, {} existing preserved", created,
				expectedUsers - created);
	}

	private void ensureDemoCatalogAndOrder() {
		if (productRepository == null || customerOrderRepository == null) {
			return;
		}
		User vendor = userRepository.findByEmail(canonicalizeRequired(properties.getVendorEmail(), "Demo email"))
				.orElseThrow(() -> new IllegalStateException("Demo vendor was not initialized"));
		List<User> vendors = new ArrayList<>();
		vendors.add(vendor);
		for (int i = 2; i < properties.getExtraVendors() + 2 && vendors.size() < 10; i++) {
			userRepository.findByEmail(DemoCatalog.deriveEmail(properties.getVendorEmail(), i).toLowerCase(Locale.ROOT))
					.ifPresent(vendors::add);
		}
		for (int i = 0; i < vendors.size(); i++) {
			ensureDemoVendorProfile(vendors.get(i), i + 1);
		}
		List<Product> catalogProducts = DemoCatalog.seedProducts(vendors, productRepository);
		List<Product> orderProducts = firstProductForEachVendor(vendors, catalogProducts);
		User customer = userRepository.findByEmail(canonicalizeRequired(properties.getCustomerEmail(), "Demo email"))
				.orElseThrow(() -> new IllegalStateException("Demo customer was not initialized"));

		ensureProduct(vendor, "Wireless Headphones",
				"Comfortable over-ear headphones with active noise cancellation.",
				new BigDecimal("2999.00"), 25, "Electronics",
				DemoCatalog.imageUrlForCategory("Electronics", 0));
		ensureProduct(vendor, "Premium Notebook",
				"Lay-flat hardcover notebook for work and study.",
				new BigDecimal("499.00"), 40, "Stationery",
				DemoCatalog.imageUrlForCategory("Stationery", 0));
		ensureProduct(vendor, "Smart Watch",
				"A lightweight smartwatch with activity tracking and phone notifications.",
				new BigDecimal("3499.00"), 20, "Electronics",
				DemoCatalog.imageUrlForCategory("Electronics", 1));
		ensureProduct(vendor, "Everyday Backpack",
				"A water-resistant backpack with a padded laptop compartment.",
				new BigDecimal("1899.00"), 30, "Fashion",
				DemoCatalog.imageUrlForCategory("Fashion", 0));
		ensureProduct(vendor, "Ceramic Coffee Mug",
				"A hand-finished ceramic mug for coffee, tea, and other hot drinks.",
				new BigDecimal("549.00"), 50, "Home & Kitchen",
				DemoCatalog.imageUrlForCategory("Home & Kitchen", 2));

		List<User> customers = demoCustomers(customer);
		OrderStatus[] statuses = {OrderStatus.PLACED, OrderStatus.PLACED, OrderStatus.FULFILLED, OrderStatus.CANCELLED};
		FulfillmentStatus[] fulfillmentStatuses = {FulfillmentStatus.PLACED, FulfillmentStatus.SHIPPED,
				FulfillmentStatus.DELIVERED, FulfillmentStatus.CANCELLED};
		PaymentMethod[] paymentMethods = {PaymentMethod.COD, PaymentMethod.DEMO_CARD,
				PaymentMethod.DEMO_CARD, PaymentMethod.COD};
		for (int i = 0; i < customers.size(); i++) {
			List<Product> products = new ArrayList<>();
			products.add(orderProducts.get(i % orderProducts.size()));
			if (orderProducts.size() > 1) {
				products.add(orderProducts.get((i + 1) % orderProducts.size()));
			}
			int statusIndex = i % statuses.length;
			ensureDemoOrder(new DemoOrderSeed(customers.get(i), products, statuses[statusIndex],
					fulfillmentStatuses[statusIndex], paymentMethods[statusIndex], i + 1));
		}
		ensureDemoReviews(customers);
	}

	private void ensureDemoVendorProfile(User vendor, int vendorNumber) {
		if (vendorProfileRepository == null) {
			return;
		}
		vendor.setVendorStatus(VendorStatus.APPROVED);
		VendorProfile profile = vendorProfileRepository.findByVendorId(vendor.getId())
				.orElseGet(() -> new VendorProfile(vendor, "Demo Store " + vendorNumber));
		profile.setStatus(VendorStatus.APPROVED);
		vendorProfileRepository.save(profile);
	}

	private List<Product> firstProductForEachVendor(List<User> vendors, List<Product> catalogProducts) {
		List<Product> products = new ArrayList<>(vendors.size());
		for (User vendor : vendors) {
			Product product = catalogProducts.stream()
					.filter(candidate -> candidate.getVendor() != null
							&& vendor.getId().equals(candidate.getVendor().getId()))
					.findFirst()
					.orElseThrow(() -> new IllegalStateException("Demo vendor has no catalog products"));
			products.add(product);
		}
		return products;
	}

	private List<User> demoCustomers(User firstCustomer) {
		List<User> customers = new ArrayList<>();
		customers.add(firstCustomer);
		for (int i = 3; i < properties.getExtraCustomers() + 3; i++) {
			findDemoCustomer(i).ifPresent(customers::add);
		}
		return customers;
	}

	private Product ensureProduct(User vendor, String name, String description, BigDecimal price, int stock,
			String category, String imageUrl) {
		Product existing = productRepository.findByNameAndVendorId(name, vendor.getId());
		if (existing != null) {
			if (!imageUrl.equals(existing.getImageUrl())) {
				existing.setImageUrl(imageUrl);
				return productRepository.save(existing);
			}
			return existing;
		}
		Product product = new Product(name, description, price, stock, category, true, vendor);
		product.setImageUrl(imageUrl);
		return productRepository.save(product);
	}

	private Optional<User> findDemoCustomer(int alias) {
		String email = DemoCatalog.deriveEmail(properties.getCustomerEmail(), alias).toLowerCase(Locale.ROOT);
		return userRepository.findByEmail(email);
	}

	private void ensureDemoOrder(DemoOrderSeed seed) {
		User customer = seed.customer();
		if (customer == null || customerOrderRepository.existsByCustomerId(customer.getId())) {
			return;
		}
		BigDecimal total = seed.products().stream()
				.map(Product::getPrice)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		CustomerOrder order = new CustomerOrder(customer, seed.status(), "INR", total);
		order.setShippingAndPayment("Demo Customer " + seed.addressNumber(),
				"999900000" + seed.addressNumber(), seed.addressNumber() + " Market Street",
				"Bengaluru", "560001", seed.paymentMethod());
		for (Product product : seed.products()) {
			OrderItem item = order.addItem(product, product.getVendor(), product.getName(), product.getPrice(), 1,
					product.getPrice());
			item.setFulfillmentStatus(seed.fulfillmentStatus());
		}
		customerOrderRepository.save(order);
	}

	private void ensureDemoReviews(List<User> customers) {
		if (productReviewRepository == null) {
			return;
		}
		for (User customer : customers) {
			Page<CustomerOrder> orderPage = customerOrderRepository.findByCustomerId(customer.getId(),
					PageRequest.of(0, 100, Sort.by(Sort.Direction.ASC, "id")));
			if (!orderPage.hasContent()) {
				continue;
			}
			List<Long> orderIds = orderPage.getContent().stream().map(CustomerOrder::getId).toList();
			List<CustomerOrder> orders = customerOrderRepository
					.findByCustomerIdAndIdInWithItems(customer.getId(), orderIds);
			for (CustomerOrder order : orders) {
				if (order.getStatus() != OrderStatus.FULFILLED) {
					continue;
				}
				for (OrderItem item : order.getItems()) {
					if (item.getFulfillmentStatus() == FulfillmentStatus.DELIVERED
							&& !productReviewRepository.existsByCustomerIdAndProductIdAndOrderId(
									customer.getId(), item.getProduct().getId(), order.getId())) {
						Product product = item.getProduct();
						int variant = Math.floorMod(customer.getEmail().hashCode() + product.getName().hashCode(), 4);
						String[] titles = {"Great quality", "Exactly as described", "Would buy again", "Very happy"};
						String[] comments = {
								"The item arrived in great condition and matched the listing.",
								"Good quality and a smooth delivery experience.",
								"Useful product and well worth the price.",
								"Everything was as expected. I would recommend it."
						};
						ProductReview review = new ProductReview(product, customer, order,
								variant == 1 ? 4 : 5, titles[variant], comments[variant]);
						review.setStatus("APPROVED");
						productReviewRepository.save(review);
					}
				}
			}
		}
	}

	private boolean ensureUser(String email, String rawPassword, Role role) {
		String canonicalEmail = canonicalizeRequired(email, "Demo email");
		requireRawPassword(rawPassword);

		User existing = userRepository.findByEmail(canonicalEmail).orElse(null);
		if (existing != null) {
			if (!existing.isActive() && properties.isActivateExistingUsers()) {
				existing.setActive(true);
				userRepository.save(existing);
			}
			return false;
		}

		User created = new User(canonicalEmail, passwordEncoder.encode(rawPassword), role, true);
		userRepository.save(created);
		return true;
	}

	private record DemoOrderSeed(User customer, List<Product> products, OrderStatus status,
			FulfillmentStatus fulfillmentStatus, PaymentMethod paymentMethod, int addressNumber) {
	}

	private static String canonicalizeRequired(String value, String fieldName) {
		if (value == null || value.isBlank() || value.trim().startsWith("${")) {
			throw new IllegalStateException(fieldName + " must be configured");
		}
		return value.trim().toLowerCase(Locale.ROOT);
	}

	private static void requireRawPassword(String rawPassword) {
		if (rawPassword == null || rawPassword.isBlank()) {
			throw new IllegalStateException("Demo password must be configured");
		}
	}
}

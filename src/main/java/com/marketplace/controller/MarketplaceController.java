package com.marketplace.controller;

import com.marketplace.dto.ApiResponse;
import com.marketplace.dto.ReviewRequest;
import com.marketplace.dto.ReviewResponse;
import com.marketplace.entity.CustomerOrder;
import com.marketplace.entity.Product;
import com.marketplace.entity.ProductReview;
import com.marketplace.entity.User;
import com.marketplace.entity.WishlistItem;
import com.marketplace.enums.Role;
import com.marketplace.repository.CustomerOrderRepository;
import com.marketplace.repository.ProductRepository;
import com.marketplace.repository.ProductReviewRepository;
import com.marketplace.repository.UserRepository;
import com.marketplace.repository.WishlistRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api")
public class MarketplaceController {
	private final UserRepository users;
	private final ProductRepository products;
	private final CustomerOrderRepository orders;
	private final ProductReviewRepository reviews;
	private final WishlistRepository wishlist;

	public MarketplaceController(UserRepository users, ProductRepository products, CustomerOrderRepository orders,
			ProductReviewRepository reviews, WishlistRepository wishlist) {
		this.users = users; this.products = products; this.orders = orders; this.reviews = reviews; this.wishlist = wishlist;
	}

	@GetMapping("/products/{productId}/reviews")
	public ApiResponse<List<ReviewResponse>> reviews(@PathVariable Long productId,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		Page<ProductReview> result = reviews.findByProductIdAndStatus(productId, "APPROVED", PageRequest.of(page, size));
		return ApiResponse.success("Reviews retrieved", result.stream().map(ReviewResponse::from).toList());
	}

	@PostMapping("/reviews")
	public ApiResponse<ReviewResponse> createReview(@Valid @RequestBody ReviewRequest request, Principal principal) {
		User customer = customer(principal);
		Product product = products.findById(request.productId()).orElseThrow(() -> new IllegalArgumentException("Product not found"));
		CustomerOrder order = orders.findByIdAndCustomerId(request.orderId(), customer.getId())
				.orElseThrow(() -> new AccessDeniedException("Order not found"));
		boolean purchased = order.getItems().stream().anyMatch(item -> item.getProduct().getId().equals(product.getId()));
		if (!purchased) throw new AccessDeniedException("Only purchased products can be reviewed");
		if (reviews.existsByCustomerIdAndProductIdAndOrderId(customer.getId(), product.getId(), order.getId()))
			throw new IllegalArgumentException("This product has already been reviewed for this order");
		ProductReview review = new ProductReview(product, customer, order, request.rating(), request.title(), request.comment());
		return ApiResponse.success("Review submitted for moderation", ReviewResponse.from(reviews.save(review)));
	}

	@PatchMapping("/admin/reviews/{id}/status")
	public ApiResponse<ReviewResponse> moderateReview(@PathVariable Long id, @RequestParam String status, Principal principal) {
		admin(principal);
		ProductReview review = reviews.findById(id).orElseThrow(() -> new IllegalArgumentException("Review not found"));
		if (!List.of("APPROVED", "REJECTED", "PENDING").contains(status.toUpperCase()))
			throw new IllegalArgumentException("Invalid review status");
		review.setStatus(status.toUpperCase());
		return ApiResponse.success("Review status updated", ReviewResponse.from(reviews.save(review)));
	}

	@GetMapping("/wishlist")
	public ApiResponse<List<Product>> wishlist(Principal principal) {
		return ApiResponse.success("Wishlist retrieved",
				wishlist.findByCustomerIdOrderByCreatedAtDesc(customer(principal).getId()).stream()
						.map(WishlistItem::getProduct).toList());
	}

	@PostMapping("/wishlist/{productId}")
	public ApiResponse<List<Product>> addWishlist(@PathVariable Long productId, Principal principal) {
		User customer = customer(principal);
		Product product = products.findByIdAndActiveTrue(productId).orElseThrow(() -> new IllegalArgumentException("Product not found"));
		if (!this.wishlist.existsByCustomerIdAndProductId(customer.getId(), productId))
			this.wishlist.save(new WishlistItem(customer, product));
		return wishlist(principal);
	}

	@DeleteMapping("/wishlist/{productId}")
	public ApiResponse<List<Product>> removeWishlist(@PathVariable Long productId, Principal principal) {
		User customer = customer(principal);
		this.wishlist.findByCustomerIdAndProductId(customer.getId(), productId).ifPresent(this.wishlist::delete);
		return wishlist(principal);
	}

	private User customer(Principal principal) {
		User user = authenticatedUser(principal);
		if (user.getRole() != Role.CUSTOMER) throw new AccessDeniedException("Customer access required");
		return user;
	}
	private User admin(Principal principal) {
		User user = authenticatedUser(principal);
		if (user.getRole() != Role.ADMIN) throw new AccessDeniedException("Admin access required");
		return user;
	}
	private User authenticatedUser(Principal principal) {
		if (!(principal instanceof JwtAuthenticationToken token)) throw new AccessDeniedException("Access denied");
		Jwt jwt = token.getToken();
		long id;
		try { id = Long.parseLong(jwt.getSubject()); } catch (NumberFormatException exception) { throw new AccessDeniedException("Access denied"); }
		return users.findById(id).filter(User::isActive).orElseThrow(() -> new AccessDeniedException("Access denied"));
	}
}

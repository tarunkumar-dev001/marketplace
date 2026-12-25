package com.marketplace.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "wishlists", uniqueConstraints = @UniqueConstraint(name = "uk_wishlist_customer_product",
		columnNames = {"customer_id", "product_id"}))
public class WishlistItem {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false) private User customer;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	protected WishlistItem() {}
	public WishlistItem(User customer, Product product) { this.customer = customer; this.product = product; }
	@PrePersist void create() { createdAt = Instant.now(); }
	public Long getId() { return id; }
	public Product getProduct() { return product; }
	public Instant getCreatedAt() { return createdAt; }
}

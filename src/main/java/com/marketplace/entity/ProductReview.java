package com.marketplace.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "product_reviews", uniqueConstraints = @UniqueConstraint(name = "uk_review_customer_product_order",
		columnNames = {"customer_id", "product_id", "order_id"}))
public class ProductReview {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false) private User customer;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
	@Column(nullable = false) private Integer rating;
	@Column(length = 120) private String title;
	@Column(length = 2000) private String comment;
	@Column(nullable = false, length = 20) private String status = "PENDING";
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	protected ProductReview() {}
	public ProductReview(Product product, User customer, CustomerOrder order, int rating, String title, String comment) {
		this.product = product; this.customer = customer; this.order = order; this.rating = rating;
		this.title = title; this.comment = comment;
	}
	@PrePersist void create() { createdAt = Instant.now(); updatedAt = createdAt; }
	@PreUpdate void update() { updatedAt = Instant.now(); }
	public Long getId() { return id; }
	public Product getProduct() { return product; }
	public User getCustomer() { return customer; }
	public CustomerOrder getOrder() { return order; }
	public Integer getRating() { return rating; }
	public String getTitle() { return title; }
	public String getComment() { return comment; }
	public String getStatus() { return status; }
	public Instant getCreatedAt() { return createdAt; }
	public void setStatus(String status) { this.status = status; }
}

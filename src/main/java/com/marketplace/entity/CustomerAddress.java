package com.marketplace.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "customer_addresses")
public class CustomerAddress {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false) private User customer;
	@Column(length = 50, nullable = false) private String label;
	@Column(name = "recipient_name", length = 120, nullable = false) private String recipientName;
	@Column(length = 20, nullable = false) private String phone;
	@Column(name = "address_line", length = 300, nullable = false) private String addressLine;
	@Column(length = 80, nullable = false) private String city;
	@Column(length = 10, nullable = false) private String pincode;
	@Column(name = "default_address", nullable = false) private boolean defaultAddress;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	protected CustomerAddress() {}
	public CustomerAddress(User customer, String label, String recipientName, String phone, String addressLine, String city, String pincode, boolean defaultAddress) {
		this.customer = customer; this.label = label; this.recipientName = recipientName; this.phone = phone;
		this.addressLine = addressLine; this.city = city; this.pincode = pincode; this.defaultAddress = defaultAddress;
	}
	@PrePersist void create() { createdAt = Instant.now(); updatedAt = createdAt; }
	@PreUpdate void update() { updatedAt = Instant.now(); }
	public Long getId() { return id; }
	public User getCustomer() { return customer; }
	public String getLabel() { return label; }
	public String getRecipientName() { return recipientName; }
	public String getPhone() { return phone; }
	public String getAddressLine() { return addressLine; }
	public String getCity() { return city; }
	public String getPincode() { return pincode; }
	public boolean isDefaultAddress() { return defaultAddress; }
}

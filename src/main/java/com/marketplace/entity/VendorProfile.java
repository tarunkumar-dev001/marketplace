package com.marketplace.entity;

import com.marketplace.enums.VendorStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "vendor_profiles")
public class VendorProfile {
	@Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "vendor_id", nullable = false, unique = true)
	private User vendor;
	@Column(name = "store_name", length = 120, nullable = false) private String storeName;
	@Column(length = 2000) private String description;
	@Column(name = "logo_url", length = 500) private String logoUrl;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20) private VendorStatus status = VendorStatus.PENDING;
	@Column(name = "commission_percent", precision = 5, scale = 2, nullable = false)
	private BigDecimal commissionPercent = BigDecimal.ZERO;
	@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;

	protected VendorProfile() {}

	public VendorProfile(User vendor, String storeName) {
		this.vendor = vendor;
		this.storeName = storeName;
		this.status = VendorStatus.PENDING;
		this.commissionPercent = BigDecimal.ZERO;
	}

	@PrePersist
	void create() {
		createdAt = Instant.now();
		updatedAt = createdAt;
	}

	@PreUpdate
	void update() {
		updatedAt = Instant.now();
	}

	public Long getId() { return id; }
	public User getVendor() { return vendor; }
	public String getStoreName() { return storeName; }
	public String getDescription() { return description; }
	public String getLogoUrl() { return logoUrl; }
	public VendorStatus getStatus() { return status; }
	public BigDecimal getCommissionPercent() { return commissionPercent; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void setDescription(String description) { this.description = description; }
	public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
	public void setStatus(VendorStatus status) {
		if (status == null) throw new IllegalArgumentException("Vendor status cannot be null");
		this.status = status;
	}
	public void setCommissionPercent(BigDecimal commissionPercent) {
		if (commissionPercent == null) throw new IllegalArgumentException("Commission percent cannot be null");
		if (commissionPercent.compareTo(BigDecimal.ZERO) < 0 || commissionPercent.compareTo(BigDecimal.valueOf(100)) > 0)
			throw new IllegalArgumentException("Commission percent must be between 0 and 100");
		this.commissionPercent = commissionPercent;
	}
}

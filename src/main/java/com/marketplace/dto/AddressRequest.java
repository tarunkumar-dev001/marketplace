package com.marketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
	@NotBlank @Size(max=50) String label,
	@NotBlank @Size(max=120) String recipientName,
	@NotBlank @Size(max=20) String phone,
	@NotBlank @Size(max=300) String addressLine,
	@NotBlank @Size(max=80) String city,
	@NotBlank @Size(max=10) String pincode,
	boolean defaultAddress
) {}

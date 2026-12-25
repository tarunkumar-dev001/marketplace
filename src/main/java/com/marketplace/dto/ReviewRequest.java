package com.marketplace.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
		@NotNull Long productId,
		@NotNull Long orderId,
		@NotNull @Min(1) @Max(5) Integer rating,
		@Size(max = 120) String title,
		@Size(max = 2000) String comment
) {}

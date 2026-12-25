package com.marketplace.dto;

import com.marketplace.entity.ProductReview;

public record ReviewResponse(Long id, Long productId, Long customerId, Integer rating, String title, String comment, String status) {
	public static ReviewResponse from(ProductReview review) {
		return new ReviewResponse(review.getId(), review.getProduct().getId(), review.getCustomer().getId(),
				review.getRating(), review.getTitle(), review.getComment(), review.getStatus());
	}
}

package com.marketplace.dto;

import com.marketplace.entity.CustomerAddress;

public record AddressResponse(Long id, String label, String recipientName, String phone, String addressLine, String city, String pincode, boolean defaultAddress) {
	public static AddressResponse from(CustomerAddress address) {
		return new AddressResponse(address.getId(), address.getLabel(), address.getRecipientName(), address.getPhone(),
				address.getAddressLine(), address.getCity(), address.getPincode(), address.isDefaultAddress());
	}
}

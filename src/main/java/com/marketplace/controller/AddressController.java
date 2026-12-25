package com.marketplace.controller;

import com.marketplace.dto.AddressRequest;
import com.marketplace.dto.AddressResponse;
import com.marketplace.dto.ApiResponse;
import com.marketplace.entity.CustomerAddress;
import com.marketplace.entity.User;
import com.marketplace.repository.CustomerAddressRepository;
import com.marketplace.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/customer/addresses")
public class AddressController {
	private final CustomerAddressRepository addresses;
	private final UserRepository users;

	public AddressController(CustomerAddressRepository addresses, UserRepository users) {
		this.addresses = addresses;
		this.users = users;
	}

	@GetMapping
	public ApiResponse<List<AddressResponse>> list(Principal principal) {
		User customer = customer(principal);
		return ApiResponse.success("Addresses retrieved", addresses.findByCustomerIdOrderByDefaultAddressDescIdAsc(customer.getId())
				.stream().map(AddressResponse::from).toList());
	}

	@PostMapping
	public ApiResponse<AddressResponse> create(@Valid @RequestBody AddressRequest request, Principal principal) {
		User customer = customer(principal);
		CustomerAddress address = new CustomerAddress(customer, request.label(), request.recipientName(), request.phone(),
				request.addressLine(), request.city(), request.pincode(), request.defaultAddress());
		return ApiResponse.success("Address created", AddressResponse.from(addresses.save(address)));
	}

	@DeleteMapping("/{id}")
	public ApiResponse<Void> delete(@PathVariable Long id, Principal principal) {
		CustomerAddress address = addresses.findById(id).orElseThrow(() -> new IllegalArgumentException("Address not found"));
		if (!address.getCustomer().getId().equals(customer(principal).getId()))
			throw new AccessDeniedException("Address access denied");
		addresses.delete(address);
		return ApiResponse.success("Address deleted", null);
	}

	private User customer(Principal principal) {
		if (!(principal instanceof JwtAuthenticationToken token)) throw new AccessDeniedException("Access denied");
		Long id;
		try { id = Long.parseLong(token.getToken().getSubject()); } catch (NumberFormatException exception) { throw new AccessDeniedException("Access denied"); }
		User user = users.findById(id).filter(User::isActive).orElseThrow(() -> new AccessDeniedException("Access denied"));
		if (user.getRole() != com.marketplace.enums.Role.CUSTOMER) throw new AccessDeniedException("Customer access required");
		return user;
	}
}

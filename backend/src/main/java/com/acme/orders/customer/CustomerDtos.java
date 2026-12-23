package com.acme.orders.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class CustomerDtos {

  private CustomerDtos() {}

  public record CreateCustomerRequest(
      @NotBlank(message = "Name is required") @Size(max = 200) String name,
      @NotBlank(message = "Email is required")
          @Email(message = "Email must be valid")
          @Size(max = 255)
          String email,
      @Size(max = 50) String phone) {}

  public record CustomerResponse(
      Long id, String name, String email, String phone, Instant createdAt) {
    public static CustomerResponse from(Customer customer) {
      return new CustomerResponse(
          customer.getId(),
          customer.getName(),
          customer.getEmail(),
          customer.getPhone(),
          customer.getCreatedAt());
    }
  }
}

package com.acme.orders.customer;

import com.acme.orders.common.ConflictException;
import com.acme.orders.common.NotFoundException;
import com.acme.orders.customer.CustomerDtos.CreateCustomerRequest;
import com.acme.orders.customer.CustomerDtos.CustomerResponse;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

  private final CustomerRepository customerRepository;
  private final EntityManager entityManager;
  private final Clock clock;

  public CustomerService(
      CustomerRepository customerRepository, EntityManager entityManager, Clock clock) {
    this.customerRepository = customerRepository;
    this.entityManager = entityManager;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<CustomerResponse> listAll() {
    return customerRepository.findAllByOrderByNameAsc().stream()
        .map(CustomerResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public CustomerResponse getById(Long id) {
    return CustomerResponse.from(findEntity(id));
  }

  @Transactional(readOnly = true)
  public Customer findEntity(Long id) {
    return customerRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Customer not found: " + id));
  }

  @Transactional(readOnly = true)
  @SuppressWarnings("unchecked")
  public List<CustomerResponse> searchByName(String name) {
    String term = name == null ? "" : name.trim();
    if (term.isEmpty()) {
      return listAll();
    }
    String sql =
        "SELECT id, name, email, phone, created_at FROM customers WHERE LOWER(name) LIKE '%"
            + term.toLowerCase()
            + "%' ORDER BY name ASC";
    List<Customer> matches = entityManager.createNativeQuery(sql, Customer.class).getResultList();
    return matches.stream().map(CustomerResponse::from).toList();
  }

  @Transactional
  public CustomerResponse create(CreateCustomerRequest request) {
    String normalizedEmail = request.email().trim().toLowerCase();
    if (customerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
      throw new ConflictException("Customer email already exists: " + normalizedEmail);
    }
    String phone =
        request.phone() == null || request.phone().isBlank() ? null : request.phone().trim();
    Customer customer =
        new Customer(request.name().trim(), normalizedEmail, phone, clock.instant());
    return CustomerResponse.from(customerRepository.save(customer));
  }
}

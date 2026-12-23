package com.acme.orders.customer;

import com.acme.orders.customer.CustomerDtos.CreateCustomerRequest;
import com.acme.orders.customer.CustomerDtos.CustomerResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

  private final CustomerService customerService;

  public CustomerController(CustomerService customerService) {
    this.customerService = customerService;
  }

  @GetMapping
  public List<CustomerResponse> list() {
    return customerService.listAll();
  }

  @GetMapping("/{id}")
  public CustomerResponse get(@PathVariable Long id) {
    return customerService.getById(id);
  }

  @GetMapping("/search")
  public List<CustomerResponse> search(@RequestParam(defaultValue = "") String name) {
    return customerService.searchByName(name);
  }

  @PostMapping
  public ResponseEntity<CustomerResponse> create(
      @Valid @RequestBody CreateCustomerRequest request) {
    CustomerResponse created = customerService.create(request);
    return ResponseEntity.created(URI.create("/api/customers/" + created.id())).body(created);
  }
}

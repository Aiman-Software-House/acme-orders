package com.acme.orders.order;

import com.acme.orders.order.OrderDtos.CreateOrderRequest;
import com.acme.orders.order.OrderDtos.DailySummaryResponse;
import com.acme.orders.order.OrderDtos.OrderDetailResponse;
import com.acme.orders.order.OrderDtos.OrderSummaryItemResponse;
import com.acme.orders.order.OrderDtos.PayOrderRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

  private final OrderService orderService;

  public OrderController(OrderService orderService) {
    this.orderService = orderService;
  }

  @PostMapping
  public ResponseEntity<OrderDetailResponse> create(
      @Valid @RequestBody CreateOrderRequest request) {
    OrderDetailResponse created = orderService.createOrder(request);
    return ResponseEntity.created(URI.create("/api/orders/" + created.id())).body(created);
  }

  @GetMapping
  public List<OrderSummaryItemResponse> list(
      @RequestParam(required = false) OrderStatus status,
      @RequestParam(required = false) Long customerId,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {
    return orderService.listOrders(status, customerId, from, to);
  }

  @GetMapping("/summary")
  public DailySummaryResponse summary(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
    return orderService.getDailySummary(date);
  }

  @GetMapping("/{id}")
  public OrderDetailResponse get(@PathVariable Long id) {
    return orderService.getOrder(id);
  }

  @GetMapping(value = "/{id}/receipt", produces = MediaType.TEXT_PLAIN_VALUE)
  public String receipt(@PathVariable Long id) {
    return orderService.formatReceipt(id);
  }

  @PostMapping("/{id}/place")
  public OrderDetailResponse place(@PathVariable Long id) {
    return orderService.placeOrder(id);
  }

  @PostMapping("/{id}/pay")
  public OrderDetailResponse pay(
      @PathVariable Long id, @Valid @RequestBody PayOrderRequest request) {
    return orderService.payOrder(id, request);
  }

  @PostMapping("/{id}/cancel")
  public OrderDetailResponse cancel(@PathVariable Long id) {
    return orderService.cancelOrder(id);
  }
}

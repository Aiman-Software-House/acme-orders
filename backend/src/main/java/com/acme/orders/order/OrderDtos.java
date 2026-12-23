package com.acme.orders.order;

import com.acme.orders.payment.PaymentMethod;
import com.acme.orders.payment.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class OrderDtos {

  private OrderDtos() {}

  public record CreateOrderRequest(
      @NotNull(message = "Customer ID is required") Long customerId,
      @NotEmpty(message = "At least one order item is required")
          List<@Valid OrderItemRequest> items) {}

  public record OrderItemRequest(
      @NotNull(message = "Product ID is required") Long productId,
      @NotNull(message = "Quantity is required")
          @Min(value = 1, message = "Quantity must be at least 1")
          Integer quantity) {}

  public record PayOrderRequest(
      @NotNull(message = "Payment method is required") PaymentMethod method,
      @DecimalMin(value = "0.01", message = "Amount must be positive")
          @Digits(integer = 10, fraction = 2, message = "Amount must have at most 2 decimal places")
          BigDecimal amount) {}

  public record OrderItemResponse(
      Long id,
      Long productId,
      String productSku,
      String productName,
      int quantity,
      BigDecimal unitPrice,
      BigDecimal lineTotal) {}

  public record PaymentResponse(
      Long id,
      BigDecimal amount,
      PaymentMethod method,
      PaymentStatus status,
      String providerRef,
      Instant createdAt) {}

  public record OrderSummaryItemResponse(
      Long id,
      Long customerId,
      String customerName,
      OrderStatus status,
      BigDecimal subtotal,
      BigDecimal tax,
      BigDecimal total,
      int itemCount,
      Instant createdAt,
      Instant updatedAt) {}

  public record OrderDetailResponse(
      Long id,
      Long customerId,
      String customerName,
      String customerEmail,
      String customerPhone,
      OrderStatus status,
      BigDecimal subtotal,
      BigDecimal tax,
      BigDecimal total,
      Instant createdAt,
      Instant updatedAt,
      List<OrderItemResponse> items,
      List<PaymentResponse> payments) {}

  public record DailySummaryResponse(
      LocalDate date,
      String timezone,
      long orderCount,
      BigDecimal totalAmount,
      Map<OrderStatus, Long> countsByStatus) {}
}

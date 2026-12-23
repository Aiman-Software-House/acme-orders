package com.acme.orders.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class ProductDtos {

  private ProductDtos() {}

  public record CreateProductRequest(
      @NotBlank(message = "SKU is required") @Size(max = 64) String sku,
      @NotBlank(message = "Name is required") @Size(max = 200) String name,
      @NotNull(message = "Price is required")
          @DecimalMin(value = "0.00", message = "Price must be non-negative")
          @Digits(integer = 10, fraction = 2, message = "Price must have at most 2 decimal places")
          BigDecimal priceMyr,
      @NotNull(message = "Stock quantity is required")
          @Min(value = 0, message = "Stock quantity must be non-negative")
          Integer stockQty,
      Boolean active) {}

  public record UpdateProductRequest(
      @NotBlank(message = "Name is required") @Size(max = 200) String name,
      @NotNull(message = "Price is required")
          @DecimalMin(value = "0.00", message = "Price must be non-negative")
          @Digits(integer = 10, fraction = 2, message = "Price must have at most 2 decimal places")
          BigDecimal priceMyr,
      @NotNull(message = "Stock quantity is required")
          @Min(value = 0, message = "Stock quantity must be non-negative")
          Integer stockQty,
      @NotNull(message = "Active flag is required") Boolean active) {}

  public record ProductResponse(
      Long id, String sku, String name, BigDecimal priceMyr, int stockQty, boolean active) {

    public static ProductResponse from(Product product) {
      return new ProductResponse(
          product.getId(),
          product.getSku(),
          product.getName(),
          product.getPriceMyr(),
          product.getStockQty(),
          product.isActive());
    }
  }
}

package com.acme.orders.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String sku;

  @Column(nullable = false, length = 200)
  private String name;

  @Column(name = "price_myr", nullable = false, precision = 12, scale = 2)
  private BigDecimal priceMyr;

  @Column(name = "stock_qty", nullable = false)
  private int stockQty;

  @Column(nullable = false)
  private boolean active;

  protected Product() {}

  public Product(String sku, String name, BigDecimal priceMyr, int stockQty, boolean active) {
    this.sku = sku;
    this.name = name;
    this.priceMyr = priceMyr;
    this.stockQty = stockQty;
    this.active = active;
  }

  public Long getId() {
    return id;
  }

  public String getSku() {
    return sku;
  }

  public void setSku(String sku) {
    this.sku = sku;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public BigDecimal getPriceMyr() {
    return priceMyr;
  }

  public void setPriceMyr(BigDecimal priceMyr) {
    this.priceMyr = priceMyr;
  }

  public int getStockQty() {
    return stockQty;
  }

  public void setStockQty(int stockQty) {
    this.stockQty = stockQty;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}

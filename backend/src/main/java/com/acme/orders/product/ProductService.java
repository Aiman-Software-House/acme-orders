package com.acme.orders.product;

import com.acme.orders.common.ConflictException;
import com.acme.orders.common.NotFoundException;
import com.acme.orders.product.ProductDtos.CreateProductRequest;
import com.acme.orders.product.ProductDtos.ProductResponse;
import com.acme.orders.product.ProductDtos.UpdateProductRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

  private final ProductRepository productRepository;

  public ProductService(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Transactional(readOnly = true)
  public List<ProductResponse> listAll() {
    return productRepository.findAllByOrderByNameAsc().stream().map(ProductResponse::from).toList();
  }

  @Transactional(readOnly = true)
  public ProductResponse getById(Long id) {
    return ProductResponse.from(findEntity(id));
  }

  @Transactional(readOnly = true)
  public Product findEntity(Long id) {
    return productRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Product not found: " + id));
  }

  @Transactional
  public ProductResponse create(CreateProductRequest request) {
    String normalizedSku = request.sku().trim().toUpperCase();
    if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
      throw new ConflictException("Product SKU already exists: " + normalizedSku);
    }
    BigDecimal price = request.priceMyr().setScale(2, RoundingMode.HALF_UP);
    boolean active = request.active() == null || request.active();
    Product product =
        new Product(normalizedSku, request.name().trim(), price, request.stockQty(), active);
    return ProductResponse.from(productRepository.save(product));
  }

  @Transactional
  public ProductResponse update(Long id, UpdateProductRequest request) {
    Product product = findEntity(id);
    product.setName(request.name().trim());
    product.setPriceMyr(request.priceMyr().setScale(2, RoundingMode.HALF_UP));
    product.setStockQty(request.stockQty());
    product.setActive(request.active());
    return ProductResponse.from(productRepository.save(product));
  }
}

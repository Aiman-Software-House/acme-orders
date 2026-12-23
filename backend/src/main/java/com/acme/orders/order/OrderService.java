package com.acme.orders.order;

import com.acme.orders.common.BadRequestException;
import com.acme.orders.common.ConflictException;
import com.acme.orders.common.NotFoundException;
import com.acme.orders.config.AcmeProperties;
import com.acme.orders.config.TimeConfig;
import com.acme.orders.customer.Customer;
import com.acme.orders.customer.CustomerRepository;
import com.acme.orders.order.OrderDtos.CreateOrderRequest;
import com.acme.orders.order.OrderDtos.DailySummaryResponse;
import com.acme.orders.order.OrderDtos.OrderDetailResponse;
import com.acme.orders.order.OrderDtos.OrderItemRequest;
import com.acme.orders.order.OrderDtos.OrderItemResponse;
import com.acme.orders.order.OrderDtos.OrderSummaryItemResponse;
import com.acme.orders.order.OrderDtos.PayOrderRequest;
import com.acme.orders.order.OrderDtos.PaymentResponse;
import com.acme.orders.payment.Payment;
import com.acme.orders.payment.PaymentService;
import com.acme.orders.payment.PaymentStatus;
import com.acme.orders.product.Product;
import com.acme.orders.product.ProductRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

  private static final BigDecimal DEFAULT_TAX_RATE = new BigDecimal("0.08");
  private static final BigDecimal HUNDRED = new BigDecimal("100");
  private static final DateTimeFormatter RECEIPT_DATE_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z");
  private static final String RECEIPT_DIVIDER = "------------------------------------------------";
  private static final String RECEIPT_DOUBLE_DIVIDER =
      "================================================";

  private final OrderRepository orderRepository;
  private final OrderItemRepository orderItemRepository;
  private final CustomerRepository customerRepository;
  private final ProductRepository productRepository;
  private final PaymentService paymentService;
  private final AcmeProperties acmeProperties;
  private final Clock clock;

  public OrderService(
      OrderRepository orderRepository,
      OrderItemRepository orderItemRepository,
      CustomerRepository customerRepository,
      ProductRepository productRepository,
      PaymentService paymentService,
      AcmeProperties acmeProperties,
      Clock clock) {
    this.orderRepository = orderRepository;
    this.orderItemRepository = orderItemRepository;
    this.customerRepository = customerRepository;
    this.productRepository = productRepository;
    this.paymentService = paymentService;
    this.acmeProperties = acmeProperties;
    this.clock = clock;
  }

  @Transactional
  public OrderDetailResponse createOrder(CreateOrderRequest request) {
    if (request.items() == null || request.items().isEmpty()) {
      throw new BadRequestException("Order must contain at least one item");
    }

    Customer customer =
        customerRepository
            .findById(request.customerId())
            .orElseThrow(
                () -> new NotFoundException("Customer not found: " + request.customerId()));

    List<PreparedLine> lines = new ArrayList<>();
    for (OrderItemRequest itemReq : request.items()) {
      if (itemReq.quantity() == null || itemReq.quantity() <= 0) {
        throw new BadRequestException("Quantity must be at least 1");
      }
      Product product =
          productRepository
              .findById(itemReq.productId())
              .orElseThrow(
                  () -> new NotFoundException("Product not found: " + itemReq.productId()));
      if (!product.isActive()) {
        throw new ConflictException("Product is inactive: " + product.getSku());
      }
      BigDecimal unitPrice = scaleMoney(product.getPriceMyr());
      lines.add(new PreparedLine(product, itemReq.quantity(), unitPrice));
    }

    BigDecimal subtotal = calculateSubtotal(lines);
    BigDecimal taxRate = resolveTaxRate();
    BigDecimal tax = calculateTax(subtotal, taxRate);
    BigDecimal total = calculateTotal(subtotal, tax);

    Instant now = clock.instant();
    Order order = new Order(customer.getId(), OrderStatus.DRAFT, subtotal, tax, total, now, now);
    order = orderRepository.save(order);

    List<OrderItem> savedItems = new ArrayList<>();
    for (PreparedLine line : lines) {
      OrderItem orderItem =
          new OrderItem(order.getId(), line.product().getId(), line.quantity(), line.unitPrice());
      savedItems.add(orderItemRepository.save(orderItem));
    }

    return buildDetailResponse(order, customer, savedItems, List.of());
  }

  @Transactional(readOnly = true)
  public List<OrderSummaryItemResponse> listOrders(
      OrderStatus status, Long customerId, Instant from, Instant to) {
    if (from != null && to != null && from.isAfter(to)) {
      throw new BadRequestException("'from' timestamp must not be after 'to' timestamp");
    }

    Specification<Order> spec =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();
          if (status != null) {
            predicates.add(cb.equal(root.get("status"), status));
          }
          if (customerId != null) {
            predicates.add(cb.equal(root.get("customerId"), customerId));
          }
          if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
          }
          if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
          }
          return cb.and(predicates.toArray(Predicate[]::new));
        };

    Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    List<Order> orders = orderRepository.findAll(spec, sort);
    if (orders.isEmpty()) {
      return List.of();
    }

    Set<Long> customerIds = orders.stream().map(Order::getCustomerId).collect(Collectors.toSet());
    Map<Long, Customer> customersById =
        customerRepository.findAllById(customerIds).stream()
            .collect(Collectors.toMap(Customer::getId, Function.identity()));

    List<Long> orderIds = orders.stream().map(Order::getId).toList();
    Map<Long, Integer> itemCountsByOrderId = new HashMap<>();
    for (OrderItem item : orderItemRepository.findByOrderIdIn(orderIds)) {
      itemCountsByOrderId.merge(item.getOrderId(), item.getQuantity(), Integer::sum);
    }

    List<OrderSummaryItemResponse> responses = new ArrayList<>(orders.size());
    for (Order order : orders) {
      Customer customer = customersById.get(order.getCustomerId());
      String customerName = customer != null ? customer.getName() : "Unknown";
      int itemCount = itemCountsByOrderId.getOrDefault(order.getId(), 0);
      responses.add(
          new OrderSummaryItemResponse(
              order.getId(),
              order.getCustomerId(),
              customerName,
              order.getStatus(),
              order.getSubtotal(),
              order.getTax(),
              order.getTotal(),
              itemCount,
              order.getCreatedAt(),
              order.getUpdatedAt()));
    }
    return responses;
  }

  @Transactional(readOnly = true)
  public OrderDetailResponse getOrder(Long id) {
    Order order = findOrderOrThrow(id);
    return loadDetail(order);
  }

  @Transactional
  public OrderDetailResponse placeOrder(Long id) {
    Order order = findOrderOrThrow(id);
    if (order.getStatus() != OrderStatus.DRAFT) {
      throw new ConflictException(
          "Only DRAFT orders can be placed; current status is " + order.getStatus());
    }

    List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
    if (items.isEmpty()) {
      throw new ConflictException("Cannot place an order with no items");
    }

    Map<Long, Integer> requiredByProductId = aggregateQuantitiesByProduct(items);
    Map<Long, Product> lockedProducts = lockProductsInOrder(requiredByProductId.keySet());

    for (Map.Entry<Long, Integer> entry : requiredByProductId.entrySet()) {
      Product product = lockedProducts.get(entry.getKey());
      int requiredQty = entry.getValue();
      if (!product.isActive()) {
        throw new ConflictException("Product is inactive: " + product.getSku());
      }
      if (product.getStockQty() < requiredQty) {
        throw new ConflictException(
            String.format(
                "Insufficient stock for product %s: available %d, required %d",
                product.getSku(), product.getStockQty(), requiredQty));
      }
    }

    for (Map.Entry<Long, Integer> entry : requiredByProductId.entrySet()) {
      Product product = lockedProducts.get(entry.getKey());
      product.setStockQty(product.getStockQty() - entry.getValue());
      productRepository.save(product);
    }

    order.setStatus(OrderStatus.PLACED);
    order.setUpdatedAt(clock.instant());
    order = orderRepository.save(order);

    return loadDetail(order);
  }

  @Transactional
  public OrderDetailResponse payOrder(Long id, PayOrderRequest request) {
    Order order = findOrderOrThrow(id);
    if (order.getStatus() != OrderStatus.PLACED) {
      throw new ConflictException(
          "Only PLACED orders can be paid; current status is " + order.getStatus());
    }

    BigDecimal amount =
        request.amount() != null ? scaleMoney(request.amount()) : scaleMoney(order.getTotal());
    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BadRequestException("Payment amount must be positive");
    }

    Payment payment = paymentService.processPayment(order.getId(), amount, request.method());
    if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
      order.setStatus(OrderStatus.PAID);
      order.setUpdatedAt(clock.instant());
      order = orderRepository.save(order);
    }

    return loadDetail(order);
  }

  @Transactional
  public OrderDetailResponse cancelOrder(Long id) {
    Order order = findOrderOrThrow(id);
    OrderStatus previousStatus = order.getStatus();
    if (previousStatus != OrderStatus.DRAFT && previousStatus != OrderStatus.PLACED) {
      throw new ConflictException(
          "Only DRAFT or PLACED orders can be cancelled; current status is " + previousStatus);
    }

    if (previousStatus == OrderStatus.PLACED) {
      List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
      Map<Long, Integer> restoreByProductId = aggregateQuantitiesByProduct(items);
      Map<Long, Product> lockedProducts = lockProductsInOrder(restoreByProductId.keySet());
      for (Map.Entry<Long, Integer> entry : restoreByProductId.entrySet()) {
        Product product = lockedProducts.get(entry.getKey());
        product.setStockQty(product.getStockQty() + entry.getValue());
        productRepository.save(product);
      }
    }

    order.setStatus(OrderStatus.CANCELLED);
    order.setUpdatedAt(clock.instant());
    order = orderRepository.save(order);

    return loadDetail(order);
  }

  @Transactional(readOnly = true)
  public DailySummaryResponse getDailySummary(LocalDate date) {
    ZonedDateTime startOfDay = date.atStartOfDay(TimeConfig.BUSINESS_ZONE);
    ZonedDateTime nextDayStart = date.plusDays(1).atStartOfDay(TimeConfig.BUSINESS_ZONE);

    List<Order> orders =
        orderRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            startOfDay.toInstant(), nextDayStart.toInstant());

    BigDecimal totalAmount = BigDecimal.ZERO;
    Map<OrderStatus, Long> countsByStatus = new EnumMap<>(OrderStatus.class);
    for (OrderStatus status : OrderStatus.values()) {
      countsByStatus.put(status, 0L);
    }

    for (Order order : orders) {
      totalAmount = totalAmount.add(order.getTotal());
      countsByStatus.merge(order.getStatus(), 1L, Long::sum);
    }

    return new DailySummaryResponse(
        date,
        TimeConfig.BUSINESS_ZONE.getId(),
        orders.size(),
        scaleMoney(totalAmount),
        countsByStatus);
  }

  @Transactional(readOnly = true)
  public String formatReceipt(Long id) {
    Order order = findOrderOrThrow(id);
    OrderDetailResponse detail = loadDetail(order);
    ZonedDateTime createdMyt = detail.createdAt().atZone(TimeConfig.BUSINESS_ZONE);
    BigDecimal taxPercent = resolveTaxRate().multiply(HUNDRED).stripTrailingZeros();

    StringBuilder sb = new StringBuilder();
    sb.append(RECEIPT_DOUBLE_DIVIDER).append('\n');
    sb.append("              ACME ORDERS SDN BHD\n");
    sb.append("                 OFFICIAL RECEIPT\n");
    sb.append(RECEIPT_DOUBLE_DIVIDER).append('\n');
    sb.append(String.format("Order ID : #%d%n", detail.id()));
    sb.append(String.format("Status   : %s%n", detail.status()));
    sb.append(String.format("Date     : %s%n", RECEIPT_DATE_FORMAT.format(createdMyt)));
    sb.append(RECEIPT_DIVIDER).append('\n');
    sb.append(String.format("Customer : %s%n", detail.customerName()));
    sb.append(String.format("Email    : %s%n", detail.customerEmail()));
    String phoneDisplay =
        detail.customerPhone() == null || detail.customerPhone().isBlank()
            ? "-"
            : detail.customerPhone();
    sb.append(String.format("Phone    : %s%n", phoneDisplay));
    sb.append(RECEIPT_DIVIDER).append('\n');
    sb.append(String.format("%-24s %4s %8s %9s%n", "Item", "Qty", "Price", "Total"));
    sb.append(RECEIPT_DIVIDER).append('\n');

    for (OrderItemResponse item : detail.items()) {
      String label = truncate(item.productName(), 24);
      sb.append(
          String.format(
              "%-24s %4d %8.2f %9.2f%n",
              label, item.quantity(), item.unitPrice(), item.lineTotal()));
    }

    sb.append(RECEIPT_DIVIDER).append('\n');
    sb.append(String.format("%-35s MYR %8.2f%n", "Subtotal", detail.subtotal()));
    sb.append(
        String.format(
            "%-35s MYR %8.2f%n", "Tax (" + taxPercent.toPlainString() + "%)", detail.tax()));
    sb.append(String.format("%-35s MYR %8.2f%n", "TOTAL", detail.total()));

    if (!detail.payments().isEmpty()) {
      sb.append(RECEIPT_DIVIDER).append('\n');
      sb.append("Payments:\n");
      for (PaymentResponse payment : detail.payments()) {
        sb.append(
            String.format(
                "  %-8s %-9s MYR %8.2f  [%s]%n",
                payment.method(),
                payment.status(),
                payment.amount(),
                payment.providerRef() == null ? "-" : payment.providerRef()));
      }
    }

    sb.append(RECEIPT_DOUBLE_DIVIDER).append('\n');
    sb.append("          Thank you for your order!\n");
    sb.append(RECEIPT_DOUBLE_DIVIDER).append('\n');
    return sb.toString();
  }

  private Order findOrderOrThrow(Long id) {
    return orderRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Order not found: " + id));
  }

  private OrderDetailResponse loadDetail(Order order) {
    Customer customer =
        customerRepository
            .findById(order.getCustomerId())
            .orElseThrow(
                () -> new NotFoundException("Customer not found: " + order.getCustomerId()));
    List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
    List<Payment> payments = paymentService.findByOrderId(order.getId());
    return buildDetailResponse(order, customer, items, payments);
  }

  private OrderDetailResponse buildDetailResponse(
      Order order, Customer customer, List<OrderItem> items, List<Payment> payments) {
    Set<Long> productIds = items.stream().map(OrderItem::getProductId).collect(Collectors.toSet());
    Map<Long, Product> productsById =
        productRepository.findAllById(productIds).stream()
            .collect(Collectors.toMap(Product::getId, Function.identity()));

    List<OrderItemResponse> itemResponses = new ArrayList<>(items.size());
    for (OrderItem item : items) {
      Product product = productsById.get(item.getProductId());
      String sku = product != null ? product.getSku() : "UNKNOWN";
      String name = product != null ? product.getName() : "Unknown Product";
      BigDecimal lineTotal =
          scaleMoney(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
      itemResponses.add(
          new OrderItemResponse(
              item.getId(),
              item.getProductId(),
              sku,
              name,
              item.getQuantity(),
              item.getUnitPrice(),
              lineTotal));
    }

    List<PaymentResponse> paymentResponses =
        payments.stream()
            .map(
                p ->
                    new PaymentResponse(
                        p.getId(),
                        p.getAmount(),
                        p.getMethod(),
                        p.getStatus(),
                        p.getProviderRef(),
                        p.getCreatedAt()))
            .toList();

    return new OrderDetailResponse(
        order.getId(),
        customer.getId(),
        customer.getName(),
        customer.getEmail(),
        customer.getPhone(),
        order.getStatus(),
        order.getSubtotal(),
        order.getTax(),
        order.getTotal(),
        order.getCreatedAt(),
        order.getUpdatedAt(),
        itemResponses,
        paymentResponses);
  }

  private Map<Long, Integer> aggregateQuantitiesByProduct(List<OrderItem> items) {
    Map<Long, Integer> totals = new TreeMap<>();
    for (OrderItem item : items) {
      totals.merge(item.getProductId(), item.getQuantity(), Integer::sum);
    }
    return totals;
  }

  private Map<Long, Product> lockProductsInOrder(Set<Long> productIds) {
    Map<Long, Product> locked = new HashMap<>();
    List<Long> sortedIds = productIds.stream().sorted().toList();
    for (Long productId : sortedIds) {
      Product product =
          productRepository
              .findByIdForUpdate(productId)
              .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
      locked.put(productId, product);
    }
    return locked;
  }

  private BigDecimal resolveTaxRate() {
    if (acmeProperties.tax() == null || acmeProperties.tax().rate() == null) {
      return DEFAULT_TAX_RATE;
    }
    return acmeProperties.tax().rate();
  }

  private BigDecimal calculateSubtotal(List<PreparedLine> lines) {
    BigDecimal subtotal = BigDecimal.ZERO;
    for (PreparedLine line : lines) {
      BigDecimal lineAmount = line.unitPrice().multiply(BigDecimal.valueOf(line.quantity()));
      subtotal = subtotal.add(lineAmount);
    }
    return scaleMoney(subtotal);
  }

  private BigDecimal calculateTax(BigDecimal subtotal, BigDecimal taxRate) {
    return scaleMoney(subtotal.multiply(taxRate));
  }

  private BigDecimal calculateTotal(BigDecimal subtotal, BigDecimal tax) {
    return scaleMoney(subtotal.add(tax));
  }

  private BigDecimal scaleMoney(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP);
  }

  private String truncate(String value, int maxLen) {
    if (value.length() <= maxLen) {
      return value;
    }
    return value.substring(0, maxLen - 3) + "...";
  }

  private record PreparedLine(Product product, int quantity, BigDecimal unitPrice) {}
}

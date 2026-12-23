package com.acme.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.orders.customer.Customer;
import com.acme.orders.customer.CustomerRepository;
import com.acme.orders.order.Order;
import com.acme.orders.order.OrderItemRepository;
import com.acme.orders.order.OrderRepository;
import com.acme.orders.order.OrderStatus;
import com.acme.orders.payment.PaymentRepository;
import com.acme.orders.product.Product;
import com.acme.orders.product.ProductRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class OrderApiTests {

  @Autowired private WebApplicationContext context;
  @Autowired private CustomerRepository customerRepository;
  @Autowired private ProductRepository productRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private OrderItemRepository orderItemRepository;
  @Autowired private PaymentRepository paymentRepository;

  private MockMvc mockMvc;
  private Customer customerWithPhone;
  private Customer customerNoPhone;
  private Product kopi;
  private Product teh;
  private Product keropok;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    paymentRepository.deleteAll();
    orderItemRepository.deleteAll();
    orderRepository.deleteAll();
    productRepository.deleteAll();
    customerRepository.deleteAll();

    Instant now = Instant.parse("2026-11-10T02:00:00Z");
    customerWithPhone =
        customerRepository.save(
            new Customer("Aiman Hakim", "aiman@example.my", "+60123456701", now));
    customerNoPhone =
        customerRepository.save(new Customer("Haziq Danial", "haziq@example.my", null, now));

    kopi =
        productRepository.save(new Product("KOP-001", "Kopi O", new BigDecimal("19.99"), 20, true));
    teh =
        productRepository.save(
            new Product("TEH-002", "Teh Tarik", new BigDecimal("7.45"), 20, true));
    keropok =
        productRepository.save(
            new Product("SNK-003", "Keropok Lekor", new BigDecimal("3.33"), 20, true));
  }

  @Test
  void createOrderCalculatesExactBigDecimalTotals() throws Exception {
    // 19.99 * 3 = 59.97, 7.45 * 5 = 37.25, 3.33 * 7 = 23.31 -> subtotal = 120.53
    // tax = 120.53 * 0.08 = 9.6424 -> 9.64, total = 130.17
    String payload =
        """
        {
          "customerId": %d,
          "items": [
            { "productId": %d, "quantity": 3 },
            { "productId": %d, "quantity": 5 },
            { "productId": %d, "quantity": 7 }
          ]
        }
        """
            .formatted(customerWithPhone.getId(), kopi.getId(), teh.getId(), keropok.getId());

    mockMvc
        .perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status", is("DRAFT")))
        .andExpect(jsonPath("$.subtotal", is(120.53)))
        .andExpect(jsonPath("$.tax", is(9.64)))
        .andExpect(jsonPath("$.total", is(130.17)))
        .andExpect(jsonPath("$.items", hasSize(3)));
  }

  @Test
  void placeOrderDecrementsStockAndCancelRestoresIt() throws Exception {
    Long orderId = createSampleOrder(customerWithPhone.getId(), kopi.getId(), 4);

    mockMvc
        .perform(post("/api/orders/" + orderId + "/place"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", is("PLACED")));

    assertThat(productRepository.findById(kopi.getId()).orElseThrow().getStockQty()).isEqualTo(16);

    mockMvc
        .perform(post("/api/orders/" + orderId + "/cancel"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", is("CANCELLED")));

    assertThat(productRepository.findById(kopi.getId()).orElseThrow().getStockQty()).isEqualTo(20);
  }

  @Test
  void cancelDraftOrderDoesNotRestoreStock() throws Exception {
    Long orderId = createSampleOrder(customerWithPhone.getId(), kopi.getId(), 3);

    mockMvc
        .perform(post("/api/orders/" + orderId + "/cancel"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", is("CANCELLED")));

    assertThat(productRepository.findById(kopi.getId()).orElseThrow().getStockQty()).isEqualTo(20);
  }

  @Test
  void placeOrderWithInsufficientStockReturnsConflict() throws Exception {
    Long orderId = createSampleOrder(customerWithPhone.getId(), kopi.getId(), 25);

    mockMvc
        .perform(post("/api/orders/" + orderId + "/place"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail", containsString("Insufficient stock")));

    assertThat(productRepository.findById(kopi.getId()).orElseThrow().getStockQty()).isEqualTo(20);
  }

  @Test
  void payOrderHandlesFailureAndSuccessPaths() throws Exception {
    Long orderId = createSampleOrder(customerWithPhone.getId(), teh.getId(), 2);

    mockMvc.perform(post("/api/orders/" + orderId + "/place")).andExpect(status().isOk());

    String declinedPayload =
        """
        {
          "method": "FPX",
          "amount": 16.13
        }
        """;

    mockMvc
        .perform(
            post("/api/orders/" + orderId + "/pay")
                .contentType(MediaType.APPLICATION_JSON)
                .content(declinedPayload))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", is("PLACED")))
        .andExpect(jsonPath("$.payments", hasSize(1)))
        .andExpect(jsonPath("$.payments[0].status", is("FAILED")));

    String successPayload =
        """
        {
          "method": "CARD"
        }
        """;

    mockMvc
        .perform(
            post("/api/orders/" + orderId + "/pay")
                .contentType(MediaType.APPLICATION_JSON)
                .content(successPayload))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", is("PAID")))
        .andExpect(jsonPath("$.payments", hasSize(2)))
        .andExpect(jsonPath("$.payments[1].status", is("SUCCEEDED")));

    mockMvc.perform(post("/api/orders/" + orderId + "/cancel")).andExpect(status().isConflict());
  }

  @Test
  void dailySummaryUsesMalaysiaBusinessDateBoundary() throws Exception {
    orderRepository.save(
        new Order(
            customerWithPhone.getId(),
            OrderStatus.PAID,
            new BigDecimal("100.00"),
            new BigDecimal("8.00"),
            new BigDecimal("108.00"),
            Instant.parse("2026-11-01T02:15:00Z"),
            Instant.parse("2026-11-01T02:30:00Z")));

    orderRepository.save(
        new Order(
            customerWithPhone.getId(),
            OrderStatus.PLACED,
            new BigDecimal("50.00"),
            new BigDecimal("4.00"),
            new BigDecimal("54.00"),
            Instant.parse("2026-10-31T08:00:00Z"),
            Instant.parse("2026-10-31T08:00:00Z")));

    mockMvc
        .perform(get("/api/orders/summary").param("date", "2026-11-01"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.timezone", is("Asia/Kuala_Lumpur")))
        .andExpect(jsonPath("$.orderCount", is(1)))
        .andExpect(jsonPath("$.totalAmount", is(108.0)))
        .andExpect(jsonPath("$.countsByStatus.PAID", is(1)));

    mockMvc
        .perform(get("/api/orders/summary").param("date", "2026-10-31"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderCount", is(1)))
        .andExpect(jsonPath("$.totalAmount", is(54.0)))
        .andExpect(jsonPath("$.countsByStatus.PLACED", is(1)));
  }

  @Test
  void invalidOrderQuantityReturnsValidationProblemDetail() throws Exception {
    String payload =
        """
        {
          "customerId": null,
          "items": [
            { "productId": %d, "quantity": 1 }
          ]
        }
        """
            .formatted(kopi.getId());

    mockMvc
        .perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title", is("Validation Error")))
        .andExpect(jsonPath("$.errors.customerId").exists());
  }

  @Test
  void listOrdersFiltersByStatusAndCustomer() throws Exception {
    Long draftOrderId = createSampleOrder(customerWithPhone.getId(), kopi.getId(), 1);
    Long placedOrderId = createSampleOrder(customerNoPhone.getId(), teh.getId(), 2);
    mockMvc.perform(post("/api/orders/" + placedOrderId + "/place")).andExpect(status().isOk());

    mockMvc
        .perform(get("/api/orders").param("status", "PLACED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id", is(placedOrderId.intValue())));

    mockMvc
        .perform(get("/api/orders").param("customerId", customerWithPhone.getId().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id", is(draftOrderId.intValue())));
  }

  @Test
  void receiptHandlesNullPhoneGracefully() throws Exception {
    Long orderId = createSampleOrder(customerWithPhone.getId(), kopi.getId(), 2);

    mockMvc
        .perform(get("/api/orders/" + orderId + "/receipt"))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
        .andExpect(content().string(containsString("ACME ORDERS SDN BHD")))
        .andExpect(content().string(containsString("Aiman Hakim")))
        .andExpect(content().string(containsString("Phone    : +60123456701")))
        .andExpect(content().string(containsString("Kopi O")));
  }

  @Test
  void createdOrderTimestampMatchesRequestWindow() throws Exception {
    Instant startedAt = Instant.now();
    for (int i = 0; i < 11; i++) {
      createSampleOrder(customerWithPhone.getId(), kopi.getId(), 1);
    }
    Order latest =
        orderRepository.findAll().stream().max(Comparator.comparing(Order::getId)).orElseThrow();
    assertThat(latest.getCreatedAt().truncatedTo(ChronoUnit.SECONDS))
        .isEqualTo(startedAt.truncatedTo(ChronoUnit.SECONDS));
  }

  private Long createSampleOrder(Long customerId, Long productId, int quantity) throws Exception {
    String payload =
        """
        {
          "customerId": %d,
          "items": [
            { "productId": %d, "quantity": %d }
          ]
        }
        """
            .formatted(customerId, productId, quantity);

    mockMvc
        .perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isCreated());

    return orderRepository.findAll().stream().map(Order::getId).max(Long::compareTo).orElseThrow();
  }
}

package com.acme.orders;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.orders.order.OrderItemRepository;
import com.acme.orders.order.OrderRepository;
import com.acme.orders.payment.PaymentRepository;
import com.acme.orders.product.Product;
import com.acme.orders.product.ProductRepository;
import java.math.BigDecimal;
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
class ProductApiTests {

  @Autowired private WebApplicationContext context;
  @Autowired private ProductRepository productRepository;
  @Autowired private OrderItemRepository orderItemRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private PaymentRepository paymentRepository;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    paymentRepository.deleteAll();
    orderItemRepository.deleteAll();
    orderRepository.deleteAll();
    productRepository.deleteAll();
  }

  @Test
  void createListGetAndUpdateProduct() throws Exception {
    String createPayload =
        """
        {
          "sku": "kop-900",
          "name": "Kopi O Peng Bottle",
          "priceMyr": 12.50,
          "stockQty": 25
        }
        """;

    mockMvc
        .perform(
            post("/api/products").contentType(MediaType.APPLICATION_JSON).content(createPayload))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.sku", is("KOP-900")))
        .andExpect(jsonPath("$.priceMyr", is(12.5)))
        .andExpect(jsonPath("$.stockQty", is(25)))
        .andExpect(jsonPath("$.active", is(true)));

    Long id = productRepository.findBySkuIgnoreCase("KOP-900").orElseThrow().getId();

    mockMvc
        .perform(get("/api/products"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)));

    String updatePayload =
        """
        {
          "name": "Kopi O Peng Bottle 500ml",
          "priceMyr": 14.90,
          "stockQty": 40,
          "active": false
        }
        """;

    mockMvc
        .perform(
            put("/api/products/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updatePayload))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name", is("Kopi O Peng Bottle 500ml")))
        .andExpect(jsonPath("$.priceMyr", is(14.9)))
        .andExpect(jsonPath("$.stockQty", is(40)))
        .andExpect(jsonPath("$.active", is(false)));
  }

  @Test
  void duplicateSkuReturnsConflictProblemDetail() throws Exception {
    productRepository.save(
        new Product("DUP-001", "Existing Item", new BigDecimal("9.99"), 10, true));

    String payload =
        """
        {
          "sku": "dup-001",
          "name": "Another Item",
          "priceMyr": 5.00,
          "stockQty": 5
        }
        """;

    mockMvc
        .perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.title", is("Conflict")));
  }

  @Test
  void invalidProductReturnsValidationProblemDetail() throws Exception {
    String payload =
        """
        {
          "sku": "",
          "name": "Bad Price",
          "priceMyr": -1.00,
          "stockQty": -5
        }
        """;

    mockMvc
        .perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title", is("Validation Error")))
        .andExpect(jsonPath("$.errors.sku").exists())
        .andExpect(jsonPath("$.errors.priceMyr").exists())
        .andExpect(jsonPath("$.errors.stockQty").exists());
  }
}

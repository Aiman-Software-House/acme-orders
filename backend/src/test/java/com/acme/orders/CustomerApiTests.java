package com.acme.orders;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.orders.customer.CustomerRepository;
import com.acme.orders.order.OrderRepository;
import com.acme.orders.payment.PaymentRepository;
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
class CustomerApiTests {

  @Autowired private WebApplicationContext context;
  @Autowired private CustomerRepository customerRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private PaymentRepository paymentRepository;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    paymentRepository.deleteAll();
    orderRepository.deleteAll();
    customerRepository.deleteAll();
  }

  @Test
  void createGetListAndSearchCustomer() throws Exception {
    String payload =
        """
        {
          "name": "Aisyah Rahman",
          "email": "aisyah.rahman@example.my",
          "phone": "+60123456789"
        }
        """;

    mockMvc
        .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").isNumber())
        .andExpect(jsonPath("$.name", is("Aisyah Rahman")))
        .andExpect(jsonPath("$.email", is("aisyah.rahman@example.my")))
        .andExpect(jsonPath("$.phone", is("+60123456789")));

    mockMvc
        .perform(get("/api/customers"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
        .andExpect(jsonPath("$[*].email", hasItem("aisyah.rahman@example.my")));

    mockMvc
        .perform(get("/api/customers/search").param("name", "aisyah"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name", is("Aisyah Rahman")));
  }

  @Test
  void duplicateEmailReturnsConflictProblemDetail() throws Exception {
    String payload =
        """
        {
          "name": "Faris Lee",
          "email": "faris.lee@example.my"
        }
        """;

    mockMvc
        .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isCreated());

    mockMvc
        .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.title", is("Conflict")));
  }

  @Test
  void invalidCustomerReturnsValidationProblemDetail() throws Exception {
    String payload =
        """
        {
          "name": "",
          "email": "not-an-email"
        }
        """;

    mockMvc
        .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title", is("Validation Error")))
        .andExpect(jsonPath("$.errors.name").exists())
        .andExpect(jsonPath("$.errors.email").exists());
  }

  @Test
  void missingCustomerReturnsNotFoundProblemDetail() throws Exception {
    mockMvc
        .perform(get("/api/customers/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.title", is("Resource Not Found")));
  }
}

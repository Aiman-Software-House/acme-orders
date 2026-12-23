package com.acme.orders.payment;

import com.acme.orders.payment.PaymentGateway.PaymentGatewayResult;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

  private final PaymentRepository paymentRepository;
  private final PaymentGateway paymentGateway;
  private final Clock clock;

  public PaymentService(
      PaymentRepository paymentRepository, PaymentGateway paymentGateway, Clock clock) {
    this.paymentRepository = paymentRepository;
    this.paymentGateway = paymentGateway;
    this.clock = clock;
  }

  @Transactional
  public Payment processPayment(Long orderId, BigDecimal amount, PaymentMethod method) {
    BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.HALF_UP);
    PaymentGatewayResult result = paymentGateway.charge(orderId, normalizedAmount, method);
    PaymentStatus status = result.succeeded() ? PaymentStatus.SUCCEEDED : PaymentStatus.FAILED;
    Payment payment =
        new Payment(
            orderId, normalizedAmount, method, status, result.providerRef(), clock.instant());
    return paymentRepository.save(payment);
  }

  @Transactional(readOnly = true)
  public List<Payment> findByOrderId(Long orderId) {
    return paymentRepository.findByOrderIdOrderByCreatedAtAsc(orderId);
  }
}

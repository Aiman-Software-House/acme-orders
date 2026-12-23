package com.acme.orders.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Component;

@Component
public class FakePaymentGateway implements PaymentGateway {

  private static final BigDecimal DECLINE_SEN = new BigDecimal("0.13");
  private final AtomicLong sequence = new AtomicLong(1);

  @Override
  public PaymentGatewayResult charge(Long orderId, BigDecimal amount, PaymentMethod method) {
    BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
    BigDecimal fractional = normalized.remainder(BigDecimal.ONE).abs();
    long seq = sequence.getAndIncrement();
    String prefix = method.name().substring(0, 2);

    if (fractional.compareTo(DECLINE_SEN) == 0) {
      String ref = String.format("FAKE-DECL-%s-%d-%04d", prefix, orderId, seq);
      return new PaymentGatewayResult(false, ref, "Payment declined by gateway");
    }

    String ref = String.format("FAKE-OK-%s-%d-%04d", prefix, orderId, seq);
    return new PaymentGatewayResult(true, ref, null);
  }
}

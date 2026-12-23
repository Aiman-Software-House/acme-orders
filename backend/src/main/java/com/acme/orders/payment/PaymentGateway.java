package com.acme.orders.payment;

import java.math.BigDecimal;

public interface PaymentGateway {

  PaymentGatewayResult charge(Long orderId, BigDecimal amount, PaymentMethod method);

  record PaymentGatewayResult(boolean succeeded, String providerRef, String failureReason) {}
}

package com.acme.orders.order;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository
    extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

  List<Order> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant start, Instant end);

  @Query(
      value = "SELECT * FROM orders WHERE CAST(created_at AT TIME ZONE 'UTC' AS date) = :date",
      nativeQuery = true)
  List<Order> findByOrderDate(@Param("date") LocalDate date);
}

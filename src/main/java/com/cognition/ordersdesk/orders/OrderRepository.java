package com.cognition.ordersdesk.orders;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findTop20ByOrderByPlacedAtDescIdDesc();
}

package com.djharo.api.order.service;

import com.djharo.api.order.model.OrderDto;

import java.util.List;
import java.util.Optional;

public interface OrderService {

    List<OrderDto> getAllOrders();

    OrderDto saveOrder(OrderDto orderDto);

    Optional<OrderDto> getOrderById(Integer id);

    Optional<OrderDto> updateOrder(Integer id, OrderDto orderDto);

    boolean deleteOrder(Integer id);
}

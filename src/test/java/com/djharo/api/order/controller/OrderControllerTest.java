package com.djharo.api.order.controller;

import com.djharo.api.order.entities.enumerated.EstadoEnum;
import com.djharo.api.order.model.OrderDto;
import com.djharo.api.order.service.OrderService;
import com.djharo.api.order.utils.JsonUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService; // Simulamos el comportamiento del servicio

    private OrderDto orderDto;

    @BeforeEach
    void setUp() {
        orderDto = OrderDto.builder()
                .id(1)
                .productId(10)
                .cantidad(2)
                .precioTotal(new BigDecimal("199.98"))
                .estado(EstadoEnum.PENDIENTE)
                .build();
    }

    @Test
    @DisplayName("GET /orders - Debe retornar la lista de pedidos con estado 200 OK")
    void getAllOrders_ShouldReturnList() throws Exception {
        when(orderService.getAllOrders()).thenReturn(List.of(orderDto));

        mockMvc.perform(get("/orders")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].productId").value(10))
                .andExpect(jsonPath("$[0].cantidad").value(2));
    }

    @Test
    @DisplayName("GET /orders/{id} - Debe retornar el pedido cuando existe")
    void getOrderById_WhenOrderExists_ShouldReturnOrder() throws Exception {
        when(orderService.getOrderById(1)).thenReturn(Optional.of(orderDto));

        mockMvc.perform(get("/orders/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(10))
                .andExpect(jsonPath("$.cantidad").value(2));
    }

    @Test
    @DisplayName("GET /orders/{id} - Debe retornar 404 si el pedido no existe")
    void getOrderById_WhenOrderDoesNotExist_ShouldReturn404() throws Exception {
        when(orderService.getOrderById(99)).thenReturn(Optional.empty());

        mockMvc.perform(get("/orders/{id}", 99)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /orders - Debe registrar un pedido y retornar 201 Created")
    void saveOrder_WithValidData_ShouldReturn201() throws Exception {
        when(orderService.saveOrder(any(OrderDto.class))).thenReturn(orderDto);

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtils.asJsonString(orderDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(10))
                .andExpect(jsonPath("$.cantidad").value(2));
    }

    @Test
    @DisplayName("POST /orders - Debe retornar 400 si faltan los datos obligatorios")
    void saveOrder_WithInvalidData_ShouldReturn400() throws Exception {
        OrderDto invalidDto = new OrderDto();

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtils.asJsonString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /orders/{id} - Debe actualizar y retornar 200 OK")
    void updateOrder_WhenExists_ShouldReturn200() throws Exception {
        when(orderService.updateOrder(eq(1), any(OrderDto.class))).thenReturn(Optional.of(orderDto));

        mockMvc.perform(put("/orders/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtils.asJsonString(orderDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(10));
    }

    @Test
    @DisplayName("PUT /orders/{id} - Debe retornar 404 si el pedido no existe")
    void updateOrder_WhenNotFound_ShouldReturn404() throws Exception {
        when(orderService.updateOrder(eq(99), any(OrderDto.class))).thenReturn(Optional.empty());

        mockMvc.perform(put("/orders/{id}", 99)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtils.asJsonString(orderDto)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /orders/{id} - Debe retornar 400 si los datos no cumplen las validaciones")
    void updateOrder_WithInvalidData_ShouldReturn400() throws Exception {
        OrderDto invalidDto = new OrderDto();
        invalidDto.setCantidad(0);

        mockMvc.perform(put("/orders/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtils.asJsonString(invalidDto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("DELETE /orders/{id} - Debe retornar 204 si se elimina con éxito")
    void deleteOrder_WhenExists_ShouldReturn204() throws Exception {
        when(orderService.deleteOrder(1)).thenReturn(true);

        mockMvc.perform(delete("/orders/{id}", 1))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /orders/{id} - Debe retornar 404 si no se encuentra el pedido")
    void deleteOrder_WhenNotFound_ShouldReturn404() throws Exception {
        when(orderService.deleteOrder(1)).thenReturn(false);

        mockMvc.perform(delete("/orders/{id}", 1))
                .andExpect(status().isNotFound());
    }
}
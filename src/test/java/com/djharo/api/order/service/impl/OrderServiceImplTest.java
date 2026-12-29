package com.djharo.api.order.service.impl;

import com.djharo.api.order.entities.OrderEntity;
import com.djharo.api.order.entities.enumerated.EstadoEnum;
import com.djharo.api.order.mapper.OrderMapper;
import com.djharo.api.order.model.OrderDto;
import com.djharo.api.order.model.ProductDto;
import com.djharo.api.order.repository.OrderEntityRepository;
import com.djharo.api.order.rest.ProductRest;
import com.djharo.api.order.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderEntityRepository orderEntityRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private ProductRest productRest;

    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private OrderServiceImpl orderService;

    private OrderEntity entity;
    private OrderDto dto;
    private ProductDto productDto;

    @BeforeEach
    void setUp() {
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation ->
                ((TransactionCallback<?>) invocation.getArgument(0))
                        .doInTransaction(mock(TransactionStatus.class)));
        lenient().doAnswer(invocation -> {
            ((Consumer<TransactionStatus>) invocation.getArgument(0))
                    .accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());

        entity = new OrderEntity();
        entity.setId(1);
        entity.setProductId(10);
        entity.setCantidad(2);
        entity.setPrecioTotal(new BigDecimal("199.98"));
        entity.setEstado(EstadoEnum.PENDIENTE);

        dto = OrderDto.builder()
                .id(1)
                .productId(10)
                .cantidad(2)
                .precioTotal(new BigDecimal("199.98"))
                .estado(EstadoEnum.PENDIENTE)
                .build();

        productDto = new ProductDto();
        productDto.setProductId(10);
        productDto.setPrecio(new BigDecimal("99.99"));
        productDto.setStock(45);
    }

    @Test
    @DisplayName("Debe retornar la lista de pedidos")
    void getAllOrders_ShouldReturnDtoList() {
        when(orderEntityRepository.findAll()).thenReturn(List.of(entity));
        when(orderMapper.toOrderDtoList(anyList())).thenReturn(List.of(dto));

        List<OrderDto> result = orderService.getAllOrders();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(10, result.getFirst().getProductId());
        verify(orderEntityRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Debe retornar el pedido existente por ID")
    void getOrderById_WhenExists_ShouldReturnDto() {
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
        when(orderMapper.toOrderDto(entity)).thenReturn(dto);

        Optional<OrderDto> result = orderService.getOrderById(1);

        assertTrue(result.isPresent());
        assertEquals(10, result.get().getProductId());
    }

    @Test
    @DisplayName("Debe retornar Optional vacío si el pedido no existe")
    void getOrderById_WhenNotExists_ShouldReturnEmptyOptional() {
        when(orderEntityRepository.findById(99)).thenReturn(Optional.empty());

        Optional<OrderDto> result = orderService.getOrderById(99);

        assertTrue(result.isEmpty());
        verify(orderMapper, never()).toOrderDto(any(OrderEntity.class));
    }

    @Test
    @DisplayName("Debe guardar el pedido y descontar el stock")
    void saveOrder_WhenStockIsEnough_ShouldSaveAndReturnDto() {
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderMapper.toOrderEntity(dto)).thenReturn(entity);
        when(orderEntityRepository.save(entity)).thenReturn(entity);
        when(orderMapper.toOrderDto(entity)).thenReturn(dto);

        OrderDto result = orderService.saveOrder(dto);

        assertNotNull(result);
        assertEquals(new BigDecimal("199.98"), entity.getPrecioTotal());
        verify(productRest).updateStockProduct(10, -2);
        verify(orderEntityRepository).save(entity);
    }

    @Test
    @DisplayName("Debe lanzar conflicto si el stock es insuficiente")
    void saveOrder_WhenStockIsInsufficient_ShouldThrowConflict() {
        productDto.setStock(1);
        when(productRest.getProductById(10)).thenReturn(productDto);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.saveOrder(dto));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(productRest, never()).updateStockProduct(anyInt(), anyInt());
        verify(orderEntityRepository, never()).save(any(OrderEntity.class));
    }

    @Test
    @DisplayName("Debe compensar el stock si falla el guardado del pedido")
    void saveOrder_WhenSaveFails_ShouldRestoreStock() {
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderMapper.toOrderEntity(dto)).thenReturn(entity);
        when(orderEntityRepository.save(entity)).thenThrow(new RuntimeException("DB error"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.saveOrder(dto));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getStatusCode());
        verify(productRest).updateStockProduct(10, -2);
        verify(productRest).updateStockProduct(10, 2);
    }

    @Test
    @DisplayName("Debe mantener el error original si también falla la compensación del stock")
    void saveOrder_WhenSaveAndCompensationFail_ShouldThrowInternalServerError() {
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderMapper.toOrderEntity(dto)).thenReturn(entity);
        when(orderEntityRepository.save(entity)).thenThrow(new RuntimeException("DB error"));
        doAnswer(invocation -> {
            Integer quantity = invocation.getArgument(1);
            if (Integer.valueOf(2).equals(quantity)) {
                throw new RuntimeException("Compensation error");
            }
            return null;
        }).when(productRest).updateStockProduct(eq(10), anyInt());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.saveOrder(dto));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getStatusCode());
        verify(productRest).updateStockProduct(10, -2);
        verify(productRest).updateStockProduct(10, 2);
    }

    @Test
    @DisplayName("Debe actualizar y retornar el pedido existente")
    void updateOrder_WhenExists_ShouldReturnUpdatedDto() {
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderEntityRepository.save(entity)).thenReturn(entity);
        when(orderMapper.toOrderDto(entity)).thenReturn(dto);

        Optional<OrderDto> result = orderService.updateOrder(1, dto);

        assertTrue(result.isPresent());
        assertEquals(new BigDecimal("199.98"), entity.getPrecioTotal());
        verify(productRest, never()).updateStockProduct(anyInt(), anyInt());
        verify(orderMapper).updateEntityFromDto(dto, entity);
        verify(orderEntityRepository).save(entity);
    }

    @Test
    @DisplayName("Debe descontar el aumento de cantidad al actualizar el pedido")
    void updateOrder_WhenQuantityIncreases_ShouldDecreaseStockDifference() {
        dto.setCantidad(5);
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderEntityRepository.save(entity)).thenReturn(entity);
        when(orderMapper.toOrderDto(entity)).thenReturn(dto);

        orderService.updateOrder(1, dto);

        verify(productRest).updateStockProduct(10, -3);
    }

    @Test
    @DisplayName("Debe devolver el stock al reducir la cantidad del pedido")
    void updateOrder_WhenQuantityDecreases_ShouldRestoreStockDifference() {
        dto.setCantidad(1);
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderEntityRepository.save(entity)).thenReturn(entity);
        when(orderMapper.toOrderDto(entity)).thenReturn(dto);

        orderService.updateOrder(1, dto);

        verify(productRest).updateStockProduct(10, 1);
    }

    @Test
    @DisplayName("Debe compensar el stock si falla la actualización del pedido")
    void updateOrder_WhenSaveFails_ShouldRestoreStockDifference() {
        dto.setCantidad(5);
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
        when(productRest.getProductById(10)).thenReturn(productDto);
        when(orderEntityRepository.save(entity)).thenThrow(new RuntimeException("DB error"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.updateOrder(1, dto));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getStatusCode());
        verify(productRest).updateStockProduct(10, -3);
        verify(productRest).updateStockProduct(10, 3);
    }

    @Test
    @DisplayName("Debe retornar Optional vacío si el pedido a actualizar no existe")
    void updateOrder_WhenNotExists_ShouldReturnEmptyOptional() {
        when(orderEntityRepository.findById(99)).thenReturn(Optional.empty());

        Optional<OrderDto> result = orderService.updateOrder(99, dto);

        assertTrue(result.isEmpty());
        verify(orderMapper, never()).updateEntityFromDto(any(), any());
        verify(orderEntityRepository, never()).save(any(OrderEntity.class));
    }

    @Test
    @DisplayName("Debe eliminar y retornar true si el pedido existe")
    void deleteOrder_WhenExists_ShouldReturnTrue() {
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));

        boolean deleted = orderService.deleteOrder(1);

        assertTrue(deleted);
        verify(productRest).updateStockProduct(10, 2);
        verify(orderEntityRepository).delete(entity);
    }

    @Test
    @DisplayName("Debe retornar false y no eliminar si el pedido no existe")
    void deleteOrder_WhenNotExists_ShouldReturnFalse() {
        when(orderEntityRepository.findById(99)).thenReturn(Optional.empty());

        boolean deleted = orderService.deleteOrder(99);

        assertFalse(deleted);
        verify(productRest, never()).updateStockProduct(anyInt(), anyInt());
        verify(orderEntityRepository, never()).delete(any(OrderEntity.class));
    }

    @Test
    @DisplayName("Debe compensar el stock si falla la eliminación del pedido")
    void deleteOrder_WhenDeleteFails_ShouldRevertStockRestoration() {
        when(orderEntityRepository.findById(1)).thenReturn(Optional.of(entity));
        doAnswer(invocation -> {
            throw new RuntimeException("DB error");
        }).when(orderEntityRepository).delete(entity);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> orderService.deleteOrder(1));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, exception.getStatusCode());
        verify(productRest).updateStockProduct(10, 2);
        verify(productRest).updateStockProduct(10, -2);
    }
}

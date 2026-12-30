package com.djharo.api.order.service.impl;

import com.djharo.api.order.entities.OrderEntity;
import com.djharo.api.order.exception.custom.InsufficientStockException;
import com.djharo.api.order.exception.custom.InvalidOrderModificationException;
import com.djharo.api.order.exception.custom.ProductNotFoundException;
import com.djharo.api.order.mapper.OrderMapper;
import com.djharo.api.order.model.OrderDto;
import com.djharo.api.order.model.ProductDto;
import com.djharo.api.order.repository.OrderEntityRepository;
import com.djharo.api.order.rest.ProductRest;
import com.djharo.api.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final ProductRest productRest;
    private final OrderEntityRepository orderEntityRepository;
    private final OrderMapper orderMapper;
    private final TransactionTemplate transactionTemplate; // Inyectado automáticamente por Spring Boot

    @Override
    @Transactional(readOnly = true)
    public List<OrderDto> getAllOrders() {
        return orderMapper.toOrderDtoList(orderEntityRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderDto> getOrderById(Integer id) {
        return orderEntityRepository.findById(id)
                .map(orderMapper::toOrderDto);
    }

    @Override
    public OrderDto saveOrder(OrderDto orderDto) {

        // 1. Validar disponibilidad en el microservicio de productos
        ProductDto product = getExistingProductOrBadRequest(orderDto.getProductId());

        if (product.getStock() < orderDto.getCantidad()) {
            throw new InsufficientStockException("Stock insuficiente para el producto " + orderDto.getProductId());
        }

        // 2. Descontar stock en el microservicio de productos
        productRest.updateStockProduct(orderDto.getProductId(), -orderDto.getCantidad());

        try {
            // 3. Guardar pedido con transacción programática (blinda el COMMIT)
            return transactionTemplate.execute(status -> {
                OrderEntity orderEntity = orderMapper.toOrderEntity(orderDto);
                orderEntity.setPrecioTotal(product.getPrecio().multiply(BigDecimal.valueOf(orderDto.getCantidad())));
                OrderEntity orderEntitySaved = orderEntityRepository.save(orderEntity);
                return orderMapper.toOrderDto(orderEntitySaved);
            });
        } catch (Exception e) {
            // 4. COMPENSACIÓN SAGA: si falla el save o el COMMIT, devolvemos el stock
            compensateStock(orderDto.getProductId(), orderDto.getCantidad());

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al guardar el pedido. El stock ha sido restaurado.", e
            );
        }
    }

    @Override
    public Optional<OrderDto> updateOrder(Integer id, OrderDto orderDto) {
        //Por sencillez y no es el objetivo de este proyecto solo se podria modificar el mismo producto del pedido y la cantidad. No se puede cambiar el producto de un pedido ya creado.
        return orderEntityRepository.findById(id)
                .map(orderFound -> {
                    // 1. Bloquear cambio de producto
                    if (!orderFound.getProductId().equals(orderDto.getProductId())) {
                        throw new InvalidOrderModificationException("No se permite cambiar el producto de un pedido existente");
                    }

                    // 2. Calcular diferencia de stock y actualizar en microservicio de productos
                    ProductDto product = getExistingProductOrBadRequest(orderFound.getProductId());
                    int difference = orderDto.getCantidad() - orderFound.getCantidad();

                    if (difference > 0) {
                        if (product.getStock() < difference) {
                            throw new InsufficientStockException("Stock insuficiente para el producto " + orderDto.getProductId());
                        }
                        productRest.updateStockProduct(orderFound.getProductId(), -difference);
                    } else if (difference < 0) {
                        productRest.updateStockProduct(orderFound.getProductId(), -difference);
                    }

                    // 3. Actualizar pedido con transacción programática (blinda el COMMIT)
                    try {
                        return transactionTemplate.execute(status -> {
                            orderFound.setPrecioTotal(product.getPrecio().multiply(BigDecimal.valueOf(orderDto.getCantidad())));
                            orderMapper.updateEntityFromDto(orderDto, orderFound);
                            OrderEntity orderEntityUpdated = orderEntityRepository.save(orderFound);
                            return orderMapper.toOrderDto(orderEntityUpdated);
                        });
                    } catch (Exception e) {
                        // 4. COMPENSACIÓN SAGA si falla el update o el COMMIT
                        if (difference != 0) {
                            compensateStock(orderFound.getProductId(), difference);
                        }

                        throw new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Error al modificar el pedido. El stock ha sido restaurado.", e
                        );
                    }
                });
    }


    /*
        ¿Por qué es clave el boolean stockRestored?

        • Si el producto sí existía y se le sumó el stock (stockRestored = true), pero luego falla el DELETE en MySQL, la compensación vuelve a restar esas unidades.
        • Si el producto ya había sido borrado (404), el log.warn deja constancia, permite limpiar el pedido huérfano en tu base de datos y, si fallara el DELETE, no intenta compensar un producto inexistente.
        • Si el microservicio de productos está caído (503 o 502), relanza la excepción sin borrar el pedido para no perder la consistencia del inventario.
    */

    @Override
    public boolean deleteOrder(Integer id) {

        return orderEntityRepository.findById(id)
                .map(orderFound -> {

                    boolean stockRestored = false;

                    // 1. Intentar actulizar el stock al microservicio de productos antes de borrar
                    try {
                        productRest.updateStockProduct(orderFound.getProductId(), orderFound.getCantidad());
                        stockRestored = true;
                    } catch (ResponseStatusException e) { // Captura la excepción lanzada por el microservicio de productos
                        if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                            // El producto ya no existe en catálogo: registramos aviso y permitimos borrar el pedido
                            log.warn("No se devolvió stock al eliminar el pedido {} porque el producto {} ya no existe",
                                    id, orderFound.getProductId());
                        } else {
                            // Si el microservicio está caído (503) o falla (502), abortamos el borrado
                            throw e;
                        }
                    }

                    // 2. Eliminar el pedido en BD con transacción programática (blinda el COMMIT)
                    try {
                        transactionTemplate.executeWithoutResult(status ->
                                orderEntityRepository.delete(orderFound)
                        );
                        return true;
                    } catch (Exception e) {
                        // 3. COMPENSACIÓN SAGA: solo revertimos stock si realmente llegamos a devolverlo en el paso 1
                        if (stockRestored) {
                            compensateStock(orderFound.getProductId(), -orderFound.getCantidad());
                        }

                        throw new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Error al eliminar el pedido. El stock ha sido revertido.", e
                        );
                    }
                })
                .orElse(false);
    }

    /*

    Conflicto semántico en saveOrder y updateOrder: ¿404 Not Found o 400 Bad Request?

    Detalle interesante de diseño REST:
    • Cuando se hace GET /orders/99, que devuelva 404 Not Found significa "el pedido 99 no existe".
    • Pero cuando se hace POST /orders enviando en el JSON {"productId": 99, "cantidad": 2}, el recurso /orders sí existe; lo que es inválido es un dato dentro del cuerpo de la petición (productId: 99 no existe). Si se devuelve 404, el cliente de tu API puede pensar que la URL /orders está mal escrita.
    • Buena práctica: En ProductRestImpl siguo lanzando 404 Not Found, pero en OrderServiceImpl (al crear o actualizar un pedido) capturo ese 404 y decido si lo dejo pasar como 404 con un mensaje muy claro ("El producto con ID X no existe") o lo traduzco a 400 Bad Request / 422 Unprocessable Entity.
    *  En este caso he decidido traducirlo a 400 Bad Request porque el recurso /orders sí existe, lo que es inválido es un dato dentro del cuerpo de la petición (productId: 99 no existe).

    */

    private ProductDto getExistingProductOrBadRequest(Integer productId) {
        try {
            return productRest.getProductById(productId);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ProductNotFoundException(
                        "No se puede procesar el pedido: el producto con ID " + productId + " no existe");
            }
            throw e; // Si es 502 Bad Gateway o 503 Service Unavailable, lo deja pasar tal cual
        }
    }


    private void compensateStock(Integer productId, int quantityAdjustment) {
        try {
            productRest.updateStockProduct(productId, quantityAdjustment);
        } catch (Exception exCompensacion) {
            log.error("CRÍTICO: No se pudo compensar el stock del producto {} con ajuste {}",
                    productId, quantityAdjustment, exCompensacion);
        }
    }
}
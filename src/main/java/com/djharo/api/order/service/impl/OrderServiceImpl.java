package com.djharo.api.order.service.impl;

import com.djharo.api.order.entities.OrderEntity;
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
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private final ProductRest productRest;

    private final OrderEntityRepository orderEntityRepository;

    private final OrderMapper orderMapper;

    @Override
    public List<OrderDto> getAllOrders() {
        List<OrderEntity> orderEntities = orderEntityRepository.findAll();
        return orderMapper.toOrderDtoList(orderEntities);
    }

    @Override
    public Optional<OrderDto> getOrderById(Integer id) {
        return orderEntityRepository.findById(id)
                .map(orderMapper::toOrderDto);
    }

    @Override
    @Transactional
    public OrderDto saveOrder(OrderDto orderDto) {

        //Solo para actulizar el stock de un producto cuando se hace un pedido
        //También se podría manejar la actualización o cancelación de un pedido en updateOrder (por ejemplo, si cambian el estado a CANCELADO o modifican la cantidad del pedido)
        //(Si Más adelante implementara la cancelación de un pedido en updateOrder, solo tendrás que llamar a productRest.actualizarStock(pedido.getProductoId(), pedido.getCantidad()) en positivo para devolver las unidades al inventario).

        ProductDto product = productRest.getProductById(orderDto.getProductId());

        if(product.getStock() < orderDto.getCantidad()){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente");
        }

        // 2. Descontar stock enviando la cantidad en NEGATIVO (-cantidad)
        productRest.updateStockProduct(orderDto.getProductId(), -orderDto.getCantidad());

        try {
            // 3. Preparar y guardar el pedido
            OrderEntity orderEntity = orderMapper.toOrderEntity(orderDto);
            orderEntity.setPrecioTotal(product.getPrecio().multiply(BigDecimal.valueOf(orderDto.getCantidad())));

            OrderEntity orderEntitySaved = orderEntityRepository.saveAndFlush(orderEntity); // saveAndFlush De esta forma se fuerza a que el INSERT se ejecute en SQL en esa misma línea; si falla por cualquier restricción de base de datos, saltará al catch inmediatamente y ejecutará tu compensación de stock sin fallos
            return orderMapper.toOrderDto(orderEntitySaved);

            //Al tener bases de datos distintas las transacciones actuan en cada uno de los micros por lo que si no falla en 2 en el micro de productos al actualizar el stock y si falla en 3 debo de dejar el stock como se encontraba inicialmente.
        } catch (Exception e) {// Patron saga (Si en el paso 3 fallara la base de datos de pedidos después de haber descontado el stock, en sistemas productivos se envía una petición de compensación para dejar el stock como estaba inicialmente).
            // 4. COMPENSACIÓN: Si falla el guardado en BD, devolvemos el stock en POSITIVO (+cantidad)
            try {//Blindar la compensación (Saga)
                productRest.updateStockProduct(orderDto.getProductId(), orderDto.getCantidad());
            } catch (Exception exCompensacion) {
                log.error("CRÍTICO: No se pudo restaurar el stock del producto " + orderDto.getProductId());
            }

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error al guardar el pedido. El stock ha sido restaurado.", e
            );
        }
    }

    /*
        Trampa sutil de Spring cuando mezclas @Transactional con try-catch:
        • Cuando el método saveOrder tiene @Transactional, Spring no envía el INSERT definitivo (COMMIT) a MySQL hasta que el método termina por completo (justo al llegar al return).
        • Si falla algo al guardar o al hacer el COMMIT en la base de datos, el catch (Exception e) capturará el error y ejecutará tu compensación (productRest.updateStockProduct(...)),
          pero debes tener en cuenta que si la excepción ocurre fuera del try (al cerrarse la transacción de Spring), el catch interno no se enteraría.
    */

    @Override
    @Transactional
    public Optional<OrderDto> updateOrder(Integer id, OrderDto orderDto) {

        return orderEntityRepository.findById(id)
                .map(orderFound -> {

                    // MapStruct hace todos los setters por mi en esta línea es necesario configurar política de control de nulos en el Mapper.
                    // Para no machacar los valores encontrados en el repo a null si alguna propiedad del Dto no viene informada es decir a null
                    orderMapper.updateEntityFromDto(orderDto, orderFound);

                    OrderEntity orderUpdate = orderEntityRepository.save(orderFound);

                    return orderMapper.toOrderDto(orderUpdate);
                });
    }

    @Override
    @Transactional//No sería necesario al realizar el existsById antes del delete.
    public boolean deleteOrder(Integer id) {
        if (orderEntityRepository.existsById(id)) {
            orderEntityRepository.deleteById(id);
            return true;
        }
        return false;
    }
}


package com.djharo.api.order.mapper;

import com.djharo.api.order.entities.OrderEntity;
import com.djharo.api.order.model.OrderDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", // Le dice a Spring que lo maneje como un componente inyectable
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE) // política de control de nulos en mi Mapper.)
        //Si algun valor llega a null en mi DTO MapStruct lo ignorará
public interface OrderMapper {

    OrderDto toOrderDto(OrderEntity orderEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "precioTotal", ignore = true) // <-- El precio siempre lo calcula el Service
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    OrderEntity toOrderEntity(OrderDto orderDto);

    List<OrderDto> toOrderDtoList(List<OrderEntity> ordersEntities);

    //Metodo para actualizar un producto
    /*
    * @MappingTarget. Esto le dice a MapStruct que no cree un objeto nuevo, sino que vuelque los datos del DTO sobre la entidad
    * que ya se encontró en la base de datos:
    * */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "productId", ignore = true) // <-- Evita cambiar el producto de un pedido ya creado
    @Mapping(target = "precioTotal", ignore = true) // <-- Evita que manipulen el total en un PUT
    @Mapping(target = "fechaCreacion", ignore = true)
    @Mapping(target = "fechaActualizacion", ignore = true)
    void updateEntityFromDto(OrderDto dto, @MappingTarget OrderEntity entity);
}
/*
¿Por qué añadir estos tres ignore = true extra?
1. precioTotal en toOrderEntity: Aunque luego en saveOrder lo sobrescribes con el cálculo real (product.getPrecio() * cantidad), ignorarlo en el Mapper deja claro por diseño que el cliente nunca puede inyectar un precio inventado en el JSON.
2. precioTotal en updateEntityFromDto: En tu updateOrder actual no recalculas el precio; si un usuario enviara "precioTotal": 0.01 en el PUT, sin este ignore lo guardaría directamente en la base de datos.
3. productId en updateEntityFromDto: Un pedido existente puede cambiar de estado (PENDIENTE → ENVIADO o CANCELADO), pero cambiarle el productId sin ajustar stocks ni precios rompería la coherencia de los datos.
*/
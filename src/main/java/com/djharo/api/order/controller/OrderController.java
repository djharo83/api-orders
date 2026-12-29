package com.djharo.api.order.controller;

import com.djharo.api.order.model.OrderDto;
import com.djharo.api.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Controlador para realizar operaciones CRUD sobre los pedidos de productos informáticos")
public class OrderController {

    private final OrderService orderService;

    // 1. OBTENER TODOS LOS PEDIDOS (GET)
    @GetMapping
    @Operation(summary = "Obtener todos los pedidos", description = "Recupera una lista completa con todos los pedidos registrados en el sistema.")
    @ApiResponse(responseCode = "200", description = "Lista de pedidos recuperada con éxito")
    public ResponseEntity<List<OrderDto>> getAllOrders() {
        return ResponseEntity.ok(orderService.getAllOrders());
    }

    // 2. OBTENER UN PEDIDO POR ID (GET)
    @GetMapping("/{id}")
    @Operation(summary = "Buscar un pedido por ID", description = "Proporciona un ID numérico para obtener los detalles de un pedido específico.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pedido encontrado correctamente"),
            @ApiResponse(responseCode = "404", description = "El pedido con el ID especificado no existe")
    })
    public ResponseEntity<OrderDto> getOrderById(@PathVariable Integer id) {
        return orderService.getOrderById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 3. CREAR UN NUEVO PEDIDO (POST)
    @PostMapping
    @Operation(summary = "Registrar un nuevo pedido", description = "Crea un pedido en la base de datos y descuenta el stock en el microservicio de productos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Pedido creado de forma exitosa"),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos o faltantes"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente para realizar el pedido"),
            @ApiResponse(responseCode = "500", description = "Error interno al guardar el pedido (stock restaurado)")
    })
    public ResponseEntity<OrderDto> saveOrder(@Valid @RequestBody OrderDto orderDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.saveOrder(orderDto));
    }

    // 4. ACTUALIZAR UN PEDIDO EXISTENTE (PUT)
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un pedido", description = "Modifica la cantidad de un pedido existente y ajusta la diferencia de stock. No permite cambiar el producto.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pedido actualizado con éxito"),
            @ApiResponse(responseCode = "400", description = "Datos erróneos o intento de cambiar el producto del pedido"),
            @ApiResponse(responseCode = "404", description = "No se encontró ningún pedido con el ID indicado"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente para ampliar el pedido"),
            @ApiResponse(responseCode = "500", description = "Error interno al modificar el pedido (stock restaurado)")
    })
    public ResponseEntity<OrderDto> updateOrder(@PathVariable Integer id, @Valid @RequestBody OrderDto updateOrderDto) {
        return orderService.updateOrder(id, updateOrderDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 5. ELIMINAR UN PEDIDO (DELETE)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un pedido por ID", description = "Elimina un pedido por su ID y devuelve las unidades al inventario de productos.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Pedido eliminado y stock devuelto con éxito"),
            @ApiResponse(responseCode = "404", description = "El ID proporcionado no coincide con ningún pedido"),
            @ApiResponse(responseCode = "500", description = "Error interno al eliminar el pedido")
    })
    public ResponseEntity<Void> deleteOrder(@PathVariable Integer id) {
        if (orderService.deleteOrder(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
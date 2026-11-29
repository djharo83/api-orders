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
    @Operation(summary = "Registrar un nuevo pedido", description = "Crea un pedido en la base de datos. La fecha de creación se genera automáticamente.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Pedido creado de forma exitosa"),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos o faltantes")
    })
    public ResponseEntity<OrderDto> saveOrder(@Valid @RequestBody OrderDto orderDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.saveOrder(orderDto));
    }

    // 4. ACTUALIZAR UN PEDIDO EXISTENTE (PUT)
    @PutMapping("/{id}")
    @Operation(summary = "Actualizar un pedido", description = "Modifica los datos de un pedido existente localizándolo mediante su ID. La fecha de actualización cambia automáticamente.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Pedido actualizado con éxito"),
            @ApiResponse(responseCode = "400", description = "Datos provistos erróneos"),
            @ApiResponse(responseCode = "404", description = "No se encontró ningún pedido con el ID indicado")
    })
    public ResponseEntity<OrderDto> updateOrder(@PathVariable Integer id, @Valid @RequestBody OrderDto updateOrderDto) {
        return orderService.updateOrder(id, updateOrderDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 5. ELIMINAR UN PEDIDO (DELETE)
    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un pedido por ID", description = "Borra físicamente un pedido del inventario usando su ID único.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Pedido eliminado con éxito (sin contenido en la respuesta)"),
            @ApiResponse(responseCode = "404", description = "El ID proporcionado no coincide con ningún pedido")
    })
    public ResponseEntity<Void> deleteOrder(@PathVariable Integer id) {
        if(orderService.deleteOrder(id)){
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
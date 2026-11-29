package com.djharo.api.order.model;

import com.djharo.api.order.entities.enumerated.EstadoEnum;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "ID único generado automáticamente", example = "1")
    private Integer id;

    @NotNull(message = "El ID del producto es obligatorio")
    @Positive(message = "El ID del producto debe ser un número positivo")
    @Schema(description = "ID del producto en api-informatica", example = "10")
    private Integer productId;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad mínima para un pedido es 1 unidad")
    @Schema(description = "Cantidad de unidades solicitadas", example = "2")
    private Integer cantidad;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Precio total calculado automáticamente", example = "199.98")
    private BigDecimal precioTotal;

    @Schema(description = "Estado actual del pedido (por defecto PENDIENTE)", example = "PENDIENTE")
    private EstadoEnum estado;

    @Schema(description = "Fecha comercial del pedido (si no se envía, toma la fecha actual)")
    private LocalDateTime fechaPedido;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Fecha de creación en base de datos")
    private LocalDateTime fechaCreacion;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Última fecha de modificación")
    private LocalDateTime fechaActualizacion;
}

/*

2. ¿Qué aporta cada anotación?
• @NotNull y @Positive / @Min(1): Evitan que entren pedidos sin producto, con cantidad 0 o con cantidad negativa (-5), lo cual sería peligroso porque al hacer -orderDto.getCantidad() en saveOrder sumarías stock en lugar de restarlo.
• @JsonProperty(access = JsonProperty.Access.READ_ONLY): Hace que Jackson ignore id, precioTotal, fechaCreacion y fechaActualizacion si alguien los envía en el JSON de entrada, pero los incluya siempre en la respuesta.
• @Schema(accessMode = Schema.AccessMode.READ_ONLY): Oculta esos campos de solo lectura en el formulario de ejemplo del POST y PUT dentro de Swagger UI, dejando el JSON de prueba limpio con solo productId, cantidad, estado y fechaPedido.
* */


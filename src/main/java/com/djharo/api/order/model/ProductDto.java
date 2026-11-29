package com.djharo.api.order.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "Modelo de datos para la transferencia de información de un producto")
public class ProductDto {

    private Integer productId;

    private BigDecimal precio;

    private Integer stock;
}

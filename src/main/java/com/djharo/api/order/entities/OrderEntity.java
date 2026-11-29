package com.djharo.api.order.entities;

import com.djharo.api.order.entities.enumerated.EstadoEnum;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter// Lombok genera automáticamente: Getters y Setters
@Entity
@Table(name = "pedidos")
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "producto_id", nullable = false)
    private Integer productId; // Aquí guardamos el ID del producto de tu api-productos

    private Integer cantidad;

    // Precio total calculado del pedido (cantidad * precio_unitario_del_producto)
    @Column(name = "precio_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoEnum estado = EstadoEnum.PENDIENTE;

    @Column(name = "fecha_pedido") //Ver si esta fecha de pedido seria o se generaria igual que la fecha de creacion del registro que se hicier automaticamente como se hace en el api de informática
    private LocalDateTime fechaPedido;

    // 1. Fecha de creación (Solo se inserta una vez, nunca se edita)
    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    // 2. Nueva columna: Fecha de última actualización (Permite modificaciones)
    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    // Este método se ejecuta AUTOMÁTICAMENTE solo en el primer INSERT
    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        this.fechaCreacion = now;
        this.fechaActualizacion = now; // Al nacer, ambas fechas coinciden

        // Si no viene una fecha específica en la petición, usa la actual por defecto
        if (this.fechaPedido == null) {
            this.fechaPedido = now;
        }
    }

    // Este método se ejecuta AUTOMÁTICAMENTE cada vez que haces un UPDATE (.save() de un id existente)
    @PreUpdate
    protected void onUpdate() {
        this.fechaActualizacion = LocalDateTime.now();
    }
}

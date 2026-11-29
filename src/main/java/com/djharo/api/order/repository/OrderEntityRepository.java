package com.djharo.api.order.repository;

import com.djharo.api.order.entities.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderEntityRepository extends JpaRepository<OrderEntity, Integer> {
    // Al heredar de JpaRepository, automáticamente gano:
    // .save(producto)     -> Para Crear y Actualizar
    // .findById(id)       -> Para Buscar por ID
    // .findAll()          -> Para Listar todos
    // .deleteById(id)     -> Para Eliminar
}

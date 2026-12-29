package com.djharo.api.order.rest.impl;

import com.djharo.api.order.model.ProductDto;
import com.djharo.api.order.rest.ProductRest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductRestImpl implements ProductRest {

    private final RestClient productRestClient;

    @Override
    public ProductDto getProductById(Integer productId) {

        try {

            ProductDto product = productRestClient.get()
                    .uri("/{id}", productId)
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "El producto con ID " + productId + " no existe"
                        );
                    })
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Petición inválida al consultar el producto: " + response.getStatusCode()
                        );
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY,
                                "Error interno en el servicio de productos: " + response.getStatusCode()
                        );
                    })
                    .body(ProductDto.class);

            if (product == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "El servicio de productos devolvió una respuesta vacía");
            }

            return product;

        } catch (ResourceAccessException e) {
            log.error("No se pudo conectar con el microservicio de productos al consultar el ID {}", productId, e);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de productos no está disponible en este momento", e
            );
        }
    }

    @Override
    public void updateStockProduct(Integer productId, Integer quantity) {

        try {

            productRestClient.patch()
                    .uri(uriBuilder -> uriBuilder
                            .path("/{id}/update-stock")
                            .queryParam("quantity", quantity)
                            .build(productId))
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "El producto con ID " + productId + " no existe"
                        );
                    })
                    .onStatus(status -> status.value() == HttpStatus.CONFLICT.value(), (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Stock insuficiente en el servicio de productos para el ID " + productId
                        );
                    })
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Petición inválida al actualizar stock: " + response.getStatusCode()
                        );
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY,
                                "Error interno en el servicio de productos: " + response.getStatusCode()
                        );
                    })
                    .toBodilessEntity();

        } catch (ResourceAccessException e) {
            log.error("No se pudo conectar con el microservicio de productos al actualizar stock del ID {}", productId, e);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de productos no está disponible en este momento", e
            );
        }
    }
}

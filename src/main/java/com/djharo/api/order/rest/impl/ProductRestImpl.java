package com.djharo.api.order.rest.impl;

import com.djharo.api.order.model.ProductDto;
import com.djharo.api.order.rest.ProductRest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class ProductRestImpl implements ProductRest {

    private final RestClient productRestClient;

    @Override
    public ProductDto getProductById(Integer productId) {

        return productRestClient
                .get()
                .uri("/{id}", productId)
                .exchange((request, response) -> {
                    if (response.getStatusCode().is4xxClientError()) {
                        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado");
                    }
                    if (response.getStatusCode().is5xxServerError()) {
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Error en el servicio remoto");
                    }

                    ProductDto product = response.bodyTo(ProductDto.class);// Nota: dentro de exchange se llama .bodyTo(), no .body()
                    if (product == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "El servicio remoto devolvió una respuesta vacía");
                    }

                    return product; //pertenece a la funcion anonima
                });
    }
        /*
        • En Java, cuando usas una expresión lambda (request, response) -> { ... }, cualquier return que pongas dentro de sus llaves pertenece únicamente a esa función anónima.
        • Al guardar el resultado en ProductDto producto = ...;, el método getProductById se quedaba con el objeto guardado en esa variable local, pero llegaba a la llave de cierre } sin haber hecho return producto;.
        • Al sustituir ProductDto producto = por return, el resultado de .exchange(...) se devuelve directamente al que llamó a getProductById.
        */

    @Override
    public void updateStockProduct(Integer productId, Integer quantity) {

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
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_GATEWAY,
                            "Error al consultar el servicio de productos: " + response.getStatusCode()
                    );
                })

                .toBodilessEntity(); //Para respuestas ResponseEntity<Void> del controlador
    }
}

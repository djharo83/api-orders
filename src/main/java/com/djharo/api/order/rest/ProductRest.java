package com.djharo.api.order.rest;

import com.djharo.api.order.model.ProductDto;

public interface ProductRest {

    ProductDto getProductById(Integer id);

    /*
        • En Java, cuando usas una expresión lambda (request, response) -> { ... }, cualquier return que pongas dentro de sus llaves pertenece únicamente a esa función anónima.
        • Al guardar el resultado en ProductDto producto = ...;, el método getProductById se quedaba con el objeto guardado en esa variable local, pero llegaba a la llave de cierre } sin haber hecho return producto;.
        • Al sustituir ProductDto producto = por return, el resultado de .exchange(...) se devuelve directamente al que llamó a getProductById.
        */
    void updateStockProduct(Integer productId, Integer quantity);
}

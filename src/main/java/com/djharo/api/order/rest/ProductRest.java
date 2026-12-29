package com.djharo.api.order.rest;

import com.djharo.api.order.model.ProductDto;

public interface ProductRest {

    ProductDto getProductById(Integer id);

    void updateStockProduct(Integer productId, Integer quantity);
}

package com.nimbleways.springboilerplate.services.implementations.handlers;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;

public interface ProductOrderHandler {

    ProductType supportedType();

    /**
     * Applies the availability rules of the product type to one ordered unit:
     * either sells it from stock, or notifies the customer why it cannot be delivered now.
     */
    void handleOrder(Product product);
}

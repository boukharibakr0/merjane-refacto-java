package com.nimbleways.springboilerplate.utils;

import com.nimbleways.springboilerplate.entities.Product;

import java.time.LocalDate;

import static com.nimbleways.springboilerplate.entities.ProductType.EXPIRABLE;
import static com.nimbleways.springboilerplate.entities.ProductType.NORMAL;
import static com.nimbleways.springboilerplate.entities.ProductType.SEASONAL;

public final class ProductFixtures {

    private ProductFixtures() {
    }

    public static Product normalProduct(String name, int available, int leadTime) {
        return new Product(null, leadTime, available, NORMAL, name, null, null, null);
    }

    public static Product seasonalProduct(String name, int available, int leadTime,
                                          LocalDate seasonStartDate, LocalDate seasonEndDate) {
        return new Product(null, leadTime, available, SEASONAL, name, null, seasonStartDate, seasonEndDate);
    }

    public static Product expirableProduct(String name, int available, int leadTime, LocalDate expiryDate) {
        return new Product(null, leadTime, available, EXPIRABLE, name, expiryDate, null, null);
    }
}

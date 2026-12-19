package com.nimbleways.springboilerplate.services.implementations.handlers;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

import static com.nimbleways.springboilerplate.entities.ProductType.EXPIRABLE;

@Component
@RequiredArgsConstructor
public class ExpirableProductHandler implements ProductOrderHandler {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    @Override
    public ProductType supportedType() {
        return EXPIRABLE;
    }

    /**
     * Sells one unit when the product is in stock and not expired. Otherwise the expiration is notified
     * and the stock is cleared, including when the product is only out of stock.
     */
    @Override
    public void handleOrder(Product product) {
        LocalDate today = LocalDate.now(clock);

        if (product.hasStock() && isNotExpired(product, today)) {
            product.removeOneUnitFromStock();
        } else {
            notificationService.sendExpirationNotification(product.getName(), product.getExpiryDate());
            product.clearStock();
        }
        productRepository.save(product);
    }

    /**
     * A product reaching its expiry date today is already considered expired.
     */
    private static boolean isNotExpired(Product product, LocalDate today) {
        return product.getExpiryDate().isAfter(today);
    }
}

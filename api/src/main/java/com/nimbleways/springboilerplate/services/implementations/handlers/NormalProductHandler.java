package com.nimbleways.springboilerplate.services.implementations.handlers;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.nimbleways.springboilerplate.entities.ProductType.NORMAL;

@Component
@RequiredArgsConstructor
public class NormalProductHandler implements ProductOrderHandler {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    @Override
    public ProductType supportedType() {
        return NORMAL;
    }

    /**
     * Sells one unit when in stock, otherwise announces the restock delay.
     * Nothing is sent when the product has no lead time.
     */
    @Override
    public void handleOrder(Product product) {
        if (product.hasStock()) {
            product.removeOneUnitFromStock();
            productRepository.save(product);
        } else if (product.getLeadTime() > 0) {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
        }
    }
}

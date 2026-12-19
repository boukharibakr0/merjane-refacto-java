package com.nimbleways.springboilerplate.services.implementations.handlers;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

import static com.nimbleways.springboilerplate.entities.ProductType.SEASONAL;

@Component
@RequiredArgsConstructor
public class SeasonalProductHandler implements ProductOrderHandler {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    @Override
    public ProductType supportedType() {
        return SEASONAL;
    }

    /**
     * Sells one unit when the product is in season and in stock. Otherwise:
     * <ul>
     *     <li>restock would arrive after the season end: the product becomes unavailable and its stock is cleared</li>
     *     <li>the season has not started yet: the customer is told the product is unavailable, stock is kept</li>
     *     <li>otherwise the restock delay is announced</li>
     * </ul>
     */
    @Override
    public void handleOrder(Product product) {
        LocalDate today = LocalDate.now(clock);

        if (isInSeason(product, today) && product.hasStock()) {
            product.removeOneUnitFromStock();
            productRepository.save(product);
        } else if (restockArrivesAfterSeasonEnd(product, today)) {
            notificationService.sendOutOfStockNotification(product.getName());
            product.clearStock();
            productRepository.save(product);
        } else if (product.getSeasonStartDate().isAfter(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
        } else {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
        }
    }

    /**
     * Bounds are exclusive: the first and last days of the season are not considered in season.
     */
    private static boolean isInSeason(Product product, LocalDate today) {
        return today.isAfter(product.getSeasonStartDate()) && today.isBefore(product.getSeasonEndDate());
    }

    private static boolean restockArrivesAfterSeasonEnd(Product product, LocalDate today) {
        return today.plusDays(product.getLeadTime()).isAfter(product.getSeasonEndDate());
    }
}

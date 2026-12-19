package com.nimbleways.springboilerplate.services.implementations.handlers;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.expirableProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@UnitTest
@ExtendWith(MockitoExtension.class)
class ExpirableProductHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2024, 6, 15);

    @Mock
    private ProductRepository productRepository;

    @Mock
    private NotificationService notificationService;

    private ExpirableProductHandler handler;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        handler = new ExpirableProductHandler(productRepository, notificationService, clock);
    }

    @Test
    void sellsOneUnitWhenNotExpiredAndInStock() {
        Product product = expirableProduct("Butter", 30, 15, TODAY.plusDays(26));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(29);
        verify(productRepository).save(product);
        verifyNoInteractions(notificationService);
    }

    @Test
    void losesItsStockAndNotifiesWhenExpired() {
        Product product = expirableProduct("Milk", 6, 90, TODAY.minusDays(2));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification("Milk", TODAY.minusDays(2));
        verify(productRepository).save(product);
    }

    @Test
    void isConsideredExpiredOnItsExpiryDate() {
        Product product = expirableProduct("Cream", 6, 90, TODAY);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification("Cream", TODAY);
    }

    @Test
    void notifiesTheExpirationWhenOutOfStockEvenIfNotExpired() {
        Product product = expirableProduct("Yogurt", 0, 15, TODAY.plusDays(26));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendExpirationNotification("Yogurt", TODAY.plusDays(26));
        verify(productRepository).save(product);
    }
}

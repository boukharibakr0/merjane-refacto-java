package com.nimbleways.springboilerplate.services.implementations.handlers;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.normalProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@UnitTest
@ExtendWith(MockitoExtension.class)
class NormalProductHandlerTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NormalProductHandler handler;

    @Test
    void sellsOneUnitWhenInStock() {
        Product product = normalProduct("USB Cable", 30, 15);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(29);
        verify(productRepository).save(product);
        verifyNoInteractions(notificationService);
    }

    @Test
    void notifiesTheRestockDelayWhenOutOfStock() {
        Product product = normalProduct("RJ45 Cable", 0, 15);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendDelayNotification(15, "RJ45 Cable");
        verifyNoInteractions(productRepository);
    }

    @Test
    void doesNothingWhenOutOfStockWithoutLeadTime() {
        Product product = normalProduct("USB Hub", 0, 0);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verifyNoInteractions(notificationService, productRepository);
    }
}

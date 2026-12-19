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

import static com.nimbleways.springboilerplate.utils.ProductFixtures.seasonalProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@UnitTest
@ExtendWith(MockitoExtension.class)
class SeasonalProductHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2024, 6, 15);

    @Mock
    private ProductRepository productRepository;

    @Mock
    private NotificationService notificationService;

    private SeasonalProductHandler handler;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        handler = new SeasonalProductHandler(productRepository, notificationService, clock);
    }

    @Test
    void sellsOneUnitWhenInSeasonAndInStock() {
        Product product = seasonalProduct("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(29);
        verify(productRepository).save(product);
        verifyNoInteractions(notificationService);
    }

    @Test
    void notifiesTheDelayWhenOutOfStockAndRestockArrivesWithinTheSeason() {
        Product product = seasonalProduct("Watermelon", 0, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendDelayNotification(15, "Watermelon");
        verifyNoInteractions(productRepository);
    }

    @Test
    void becomesUnavailableWhenRestockArrivesAfterTheSeason() {
        Product product = seasonalProduct("Strawberry", 0, 30, TODAY.minusDays(2), TODAY.plusDays(10));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendOutOfStockNotification("Strawberry");
        verify(productRepository).save(product);
    }

    @Test
    void isUnavailableBeforeTheSeasonStartsAndKeepsItsStock() {
        Product product = seasonalProduct("Grapes", 30, 15, TODAY.plusDays(180), TODAY.plusDays(240));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(30);
        verify(notificationService).sendOutOfStockNotification("Grapes");
        verifyNoInteractions(productRepository);
    }

    @Test
    void losesItsStockOnceTheSeasonIsOver() {
        Product product = seasonalProduct("Cherries", 30, 5, TODAY.minusDays(60), TODAY.minusDays(10));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendOutOfStockNotification("Cherries");
        verify(productRepository).save(product);
    }

    @Test
    void isNotSoldOnTheFirstDayOfTheSeason() {
        Product product = seasonalProduct("Peach", 30, 15, TODAY, TODAY.plusDays(60));

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isEqualTo(30);
        verify(notificationService).sendDelayNotification(15, "Peach");
    }

    @Test
    void losesItsStockOnTheLastDayOfTheSeason() {
        Product product = seasonalProduct("Apricot", 30, 15, TODAY.minusDays(60), TODAY);

        handler.handleOrder(product);

        assertThat(product.getAvailable()).isZero();
        verify(notificationService).sendOutOfStockNotification("Apricot");
        verify(productRepository).save(product);
    }
}

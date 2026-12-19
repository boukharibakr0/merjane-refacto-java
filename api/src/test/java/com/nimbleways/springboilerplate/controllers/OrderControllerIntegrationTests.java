package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerIntegrationTests {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void processOrderReturnsTheOrderId() throws Exception {
        Order order = saveOrder(normalProduct("USB Cable", 30, 15));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                        .contentType("application/json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(order.getId()));
    }

    @Test
    void processOrderHandlesEveryProductOfTheOrder() throws Exception {
        Product cable = normalProduct("USB Cable", 30, 15);
        Product butter = expirableProduct("Butter", 30, 15, TODAY.plusDays(26));
        Product watermelon = seasonalProduct("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        processOrder(saveOrder(cable, butter, watermelon));

        assertThat(availableStockOf(cable)).isEqualTo(29);
        assertThat(availableStockOf(butter)).isEqualTo(29);
        assertThat(availableStockOf(watermelon)).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void normalProductInStockIsSold() throws Exception {
        Product product = normalProduct("USB Cable", 30, 15);

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void normalProductOutOfStockNotifiesTheRestockDelay() throws Exception {
        Product product = normalProduct("USB Dongle", 0, 10);

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verify(notificationService).sendDelayNotification(10, "USB Dongle");
    }

    @Test
    void normalProductOutOfStockWithoutLeadTimeSendsNoNotification() throws Exception {
        Product product = normalProduct("USB Hub", 0, 0);

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verifyNoInteractions(notificationService);
    }

    @Test
    void seasonalProductInSeasonAndInStockIsSold() throws Exception {
        Product product = seasonalProduct("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void seasonalProductOutOfStockNotifiesTheDelayWhenRestockArrivesWithinTheSeason() throws Exception {
        Product product = seasonalProduct("Watermelon", 0, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verify(notificationService).sendDelayNotification(15, "Watermelon");
    }

    @Test
    void seasonalProductOutOfStockBecomesUnavailableWhenRestockArrivesAfterTheSeason() throws Exception {
        Product product = seasonalProduct("Strawberry", 0, 30, TODAY.minusDays(2), TODAY.plusDays(10));

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verify(notificationService).sendOutOfStockNotification("Strawberry");
    }

    @Test
    void seasonalProductIsUnavailableBeforeItsSeasonStarts() throws Exception {
        Product product = seasonalProduct("Grapes", 30, 15, TODAY.plusDays(180), TODAY.plusDays(240));

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isEqualTo(30);
        verify(notificationService).sendOutOfStockNotification("Grapes");
    }

    @Test
    void seasonalProductLosesItsStockAfterItsSeasonEnds() throws Exception {
        Product product = seasonalProduct("Cherries", 30, 5, TODAY.minusDays(60), TODAY.minusDays(10));

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verify(notificationService).sendOutOfStockNotification("Cherries");
    }

    @Test
    void expirableProductNotExpiredAndInStockIsSold() throws Exception {
        Product product = expirableProduct("Butter", 30, 15, TODAY.plusDays(26));

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isEqualTo(29);
        verifyNoInteractions(notificationService);
    }

    @Test
    void expiredProductLosesItsStockAndNotifiesTheExpiration() throws Exception {
        LocalDate expiryDate = TODAY.minusDays(2);
        Product product = expirableProduct("Milk", 6, 90, expiryDate);

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verify(notificationService).sendExpirationNotification("Milk", expiryDate);
    }

    @Test
    void expirableProductOutOfStockNotifiesTheExpirationEvenIfNotExpired() throws Exception {
        LocalDate expiryDate = TODAY.plusDays(26);
        Product product = expirableProduct("Yogurt", 0, 15, expiryDate);

        processOrder(saveOrder(product));

        assertThat(availableStockOf(product)).isZero();
        verify(notificationService).sendExpirationNotification("Yogurt", expiryDate);
    }

    private void processOrder(Order order) throws Exception {
        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                        .contentType("application/json"))
                .andExpect(status().isOk());
    }

    private Order saveOrder(Product... products) {
        productRepository.saveAll(List.of(products));
        Order order = new Order();
        order.setItems(Set.of(products));
        return orderRepository.save(order);
    }

    private int availableStockOf(Product product) {
        return productRepository.findById(product.getId()).orElseThrow().getAvailable();
    }

    private static Product normalProduct(String name, int available, int leadTime) {
        return new Product(null, leadTime, available, ProductType.NORMAL, name, null, null, null);
    }

    private static Product seasonalProduct(String name, int available, int leadTime,
                                           LocalDate seasonStartDate, LocalDate seasonEndDate) {
        return new Product(null, leadTime, available, ProductType.SEASONAL, name, null, seasonStartDate, seasonEndDate);
    }

    private static Product expirableProduct(String name, int available, int leadTime, LocalDate expiryDate) {
        return new Product(null, leadTime, available, ProductType.EXPIRABLE, name, expiryDate, null, null);
    }
}

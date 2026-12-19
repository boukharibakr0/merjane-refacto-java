package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.services.implementations.handlers.ProductOrderHandler;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.nimbleways.springboilerplate.entities.ProductType.EXPIRABLE;
import static com.nimbleways.springboilerplate.entities.ProductType.NORMAL;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.expirableProduct;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.normalProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@UnitTest
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductOrderHandler normalHandler;

    @Mock
    private ProductOrderHandler expirableHandler;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        when(normalHandler.supportedType()).thenReturn(NORMAL);
        when(expirableHandler.supportedType()).thenReturn(EXPIRABLE);
        orderService = new OrderService(orderRepository, List.of(normalHandler, expirableHandler));
    }

    @Test
    void handsEachProductToTheHandlerOfItsType() {
        Product cable = normalProduct("USB Cable", 30, 15);
        Product butter = expirableProduct("Butter", 30, 15, LocalDate.of(2024, 7, 1));
        Order order = new Order(1L, Set.of(cable, butter));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Order processedOrder = orderService.processOrder(1L);

        assertThat(processedOrder).isSameAs(order);
        verify(normalHandler).handleOrder(cable);
        verify(expirableHandler).handleOrder(butter);
    }

    @Test
    void skipsProductsWhoseTypeHasNoHandler() {
        Product productWithoutType = new Product(null, 15, 30, null, "Unknown", null, null, null);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(new Order(1L, Set.of(productWithoutType))));

        orderService.processOrder(1L);

        verify(normalHandler).supportedType();
        verify(expirableHandler).supportedType();
        verifyNoMoreInteractions(normalHandler, expirableHandler);
    }

    @Test
    void failsWhenTheOrderDoesNotExist() {
        when(orderRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.processOrder(42L))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessage("Order 42 not found");
    }
}

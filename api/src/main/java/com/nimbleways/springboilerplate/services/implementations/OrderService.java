package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.services.implementations.handlers.ProductOrderHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final Map<ProductType, ProductOrderHandler> handlersByType = new EnumMap<>(ProductType.class);

    public OrderService(OrderRepository orderRepository, List<ProductOrderHandler> handlers) {
        this.orderRepository = orderRepository;
        handlers.forEach(handler -> handlersByType.put(handler.supportedType(), handler));
    }

    /**
     * Applies the order to the stock of each ordered product, in a single transaction.
     *
     * @throws OrderNotFoundException if no order exists with this id
     */
    @Transactional
    public Order processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        order.getItems().forEach(this::handleOrderedProduct);
        return order;
    }

    /**
     * Products whose type has no handler are skipped.
     */
    private void handleOrderedProduct(Product product) {
        ProductOrderHandler handler = handlersByType.get(product.getType());
        if (handler == null) {
            log.warn("Product {} has no handled type ({}), it is skipped", product.getId(), product.getType());
            return;
        }
        handler.handleOrder(product);
    }
}

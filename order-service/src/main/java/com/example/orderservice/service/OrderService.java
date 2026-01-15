package com.example.orderservice.service;

import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.event.InventoryResponseEvent;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate;
    private final OrderSagaOrchestrator orchestrator;

    @CircuitBreaker(name = "inventory", fallbackMethod = "fallbackMethod")
    public String placeOrder(OrderRequest orderRequest) {
        log.info("Starting saga: Placing Order for Sku Code: {}", orderRequest.getSkuCode());

        Order order = Order.builder()
                .orderNumber(UUID.randomUUID().toString())
                .skuCode(orderRequest.getSkuCode())
                .price(orderRequest.getPrice())
                .quantity(orderRequest.getQuantity())
                .status(OrderStatus.PENDING)
                .build();

        orderRepository.save(order);
        String correlationId = UUID.randomUUID().toString();
        log.info("SAGA-START: Order {} saved in PENDING state. Correlation ID: [{}]", order.getOrderNumber(),
                correlationId);

        // Delegate to Orchestrator
        orchestrator.startSaga(order, correlationId);

        return "Order processing started. Tracking ID: " + correlationId;
    }

    @KafkaListener(topics = "inventory-responses")
    @Transactional
    public void handleInventoryResponse(InventoryResponseEvent event) {
        // Delegate result handling back to Orchestrator
        orchestrator.handleInventoryResult(event);
    }

    public String fallbackMethod(OrderRequest orderRequest, RuntimeException runtimeException) {
        log.error("Fallback Triggered for Order: {}. Error: {}", orderRequest.getSkuCode(),
                runtimeException.getMessage());
        return "Oops! Something went wrong, please order after some time!";
    }
}

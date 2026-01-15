package com.example.orderservice.service;

import com.example.orderservice.event.InventoryResponseEvent;
import com.example.orderservice.event.OrderPlacedEvent;
import com.example.orderservice.model.Order;
import com.example.orderservice.model.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderSagaOrchestrator {

    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;
    private final OrderRepository orderRepository;

    public void startSaga(Order order, String correlationId) {
        log.info("[{}] Orchestrator: Starting Saga for Order {}", correlationId, order.getOrderNumber());

        OrderPlacedEvent event = new OrderPlacedEvent(
                order.getOrderNumber(),
                order.getSkuCode(),
                order.getQuantity(),
                correlationId);

        kafkaTemplate.send("order-placed", event).whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("[{}] Orchestrator: Command successfully published to 'order-placed'", correlationId);
            } else {
                log.error(
                        "[{}] Orchestrator: CRITICAL - Failed to publish command to Kafka! Is Broker running? Error: {}",
                        correlationId, ex.getMessage());
            }
        });
    }

    public void handleInventoryResult(InventoryResponseEvent event) {
        String cid = event.getCorrelationId();
        log.info("[{}] Orchestrator: Received Inventory Result: {}", cid, event.getStatus());

        orderRepository.findByOrderNumber(event.getOrderNumber())
                .ifPresentOrElse(order -> {
                    if ("SUCCESS".equals(event.getStatus())) {
                        finalizeOrder(order, cid);
                    } else {
                        rejectOrder(order, cid);
                    }
                }, () -> log.error("[{}] Orchestrator: CRITICAL - Order {} not found!", cid, event.getOrderNumber()));
    }

    private void finalizeOrder(Order order, String cid) {
        order.setStatus(OrderStatus.PLACED);
        orderRepository.save(order);
        log.info("[{}] Orchestrator: SUCCESS - Order finalized.", cid);
    }

    private void rejectOrder(Order order, String cid) {
        order.setStatus(OrderStatus.REJECTED);
        orderRepository.save(order);
        log.info("[{}] Orchestrator: FAILURE - Order rejected.", cid);
        // Here we could trigger further compensations if more services existed
    }
}

package com.example.inventoryservice.service;

import com.example.inventoryservice.event.InventoryResponseEvent;
import com.example.inventoryservice.event.OrderPlacedEvent;
import com.example.inventoryservice.model.Inventory;
import com.example.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryConsumer {

    private final InventoryRepository inventoryRepository;
    private final KafkaTemplate<String, InventoryResponseEvent> kafkaTemplate;

    @KafkaListener(topics = "order-placed")
    @Transactional
    public void handleOrderPlaced(OrderPlacedEvent orderPlacedEvent) {
        log.info("Received OrderPlacedEvent for Order: {} - Sku: {}",
                orderPlacedEvent.getOrderNumber(), orderPlacedEvent.getSkuCode());

        String status = "FAILURE";

        try {
            Inventory inventory = inventoryRepository.findBySkuCode(orderPlacedEvent.getSkuCode())
                    .orElse(null);

            if (inventory != null && inventory.getQuantity() >= orderPlacedEvent.getQuantity()) {
                // Reserve stock
                inventory.setQuantity(inventory.getQuantity() - orderPlacedEvent.getQuantity());
                inventoryRepository.save(inventory);
                status = "SUCCESS";
                log.info("Inventory reserved for Order: {}", orderPlacedEvent.getOrderNumber());
            } else {
                log.warn("Inventory insufficient for Order: {}", orderPlacedEvent.getOrderNumber());
            }
        } catch (Exception e) {
            log.error("Error processing inventory for Order: {}", orderPlacedEvent.getOrderNumber(), e);
        }

        // Send response back to Order Service
        InventoryResponseEvent response = new InventoryResponseEvent(
                orderPlacedEvent.getOrderNumber(),
                status,
                orderPlacedEvent.getCorrelationId());
        kafkaTemplate.send("inventory-responses", response);
        log.info("[{}] Sent InventoryResponseEvent ({}) for Order: {}",
                orderPlacedEvent.getCorrelationId(), status, orderPlacedEvent.getOrderNumber());
    }
}

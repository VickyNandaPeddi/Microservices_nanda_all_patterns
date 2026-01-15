package com.example.inventoryservice.controller;

import com.example.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Slf4j
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    @GetMapping("/{sku-code}")
    @ResponseStatus(HttpStatus.OK)
    public boolean isInStock(@PathVariable("sku-code") String skuCode) {
        log.info("Checking inventory for sku code: {}", skuCode);
        return inventoryRepository.findBySkuCode(skuCode)
                .map(inventory -> {
                    boolean inStock = inventory.getQuantity() > 0;
                    log.info("Inventory status for {}: {}", skuCode, inStock);
                    return inStock;
                })
                .orElseGet(() -> {
                    log.warn("Sku code {} not found in inventory", skuCode);
                    return false;
                });
    }
}

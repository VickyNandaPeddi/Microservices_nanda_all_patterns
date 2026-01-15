package com.example.orderservice.service;

public enum SagaState {
    START_INVENTORY_CHECK,
    INVENTORY_RESERVED,
    INVENTORY_REJECTED,
    COMPENSATE_ORDER,
    COMPLETED
}

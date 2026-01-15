# Microservices Patterns Demonstration

This project demonstrates a robust microservices architecture using Spring Boot, Spring Cloud, Kafka, and H2 databases. It implements several key architectural patterns.

## 🏗️ Architectural Patterns Used

### 1. **API Gateway Pattern**
- **Implementation**: `api-gateway` service using Spring Cloud Gateway.
- **Purpose**: All client requests first go to the API Gateway, which routes them to the appropriate backend service. It simplifies client interaction and provides a single entry point.

### 2. **Service Discovery Pattern**
- **Implementation**: `discovery-server` using Netflix Eureka.
- **Purpose**: Allows services to find and communicate with each other without hardcoding hostnames/IPs. Each service registers itself with the Eureka server.

### 3. **Circuit Breaker Pattern**
- **Implementation**: `order-service` using Resilience4j.
- **Purpose**: Prevents a failure in one service (e.g., Inventory) from cascading to others. If the Inventory service is down, the Order service provides a fallback response instead of hanging.

### 4. **Event-Driven Architecture**
- **Implementation**: Kafka producer in `order-service` and consumer in `notification-service`.
- **Purpose**: Asynchronous communication between services. When an order is placed, a message is sent to Kafka, and the Notification service processes it whenever it's available.

### 5. **Database per Service**
- **Implementation**: Each service (`product`, `order`, `inventory`) has its own H2 database.
- **Purpose**: Ensures loose coupling and domain isolation. One service cannot directly access another service's data.

---

## 🛠️ Technology Stack
- **Framework**: Spring Boot 3.2.1
- **Languages**: Java 17
- **Discovery**: Spring Cloud Netflix Eureka
- **Gateway**: Spring Cloud Gateway
- **Messaging**: Apache Kafka
- **Resilience**: Resilience4j (Circuit Breaker)
- **Database**: H2 (In-memory)
- **Build Tool**: Maven

---

## 🚀 How to Run

### Prerequisites
- Java 17+
- Maven
- Apache Kafka (Running on localhost:9092)

### Steps
1. **Start Kafka and Zookeeper**: Ensure your Kafka broker is running.
2. **Start Services in order**:
   - `discovery-server` (Port: 8761)
   - `api-gateway` (Port: 8080)
   - `product-service` (Port: 8081)
   - `inventory-service` (Port: 8082)
   - `order-service` (Port: 8083)
   - `notification-service` (Port: 8084)

---

## 🧪 Testing with Postman

1. **Create Product**:
   - `POST http://localhost:8080/api/product`
   - Body: `{"name": "iPhone 15", "description": "Latest Apple phone", "price": 999.99}`

2. **Check Inventory**:
   - `GET http://localhost:8080/api/inventory/iphone_13`
   - Result: `true` (Pre-loaded data)

3. **Place Order**:
   - `POST http://localhost:8080/api/order`
   - Body: `{"skuCode": "iphone_13", "price": 1200.0, "quantity": 1}`
   - Result: `Order Placed Successfully` (Triggers Kafka event)

4. **Verify Circuit Breaker**:
   - Stop `inventory-service`.
   - Call `POST http://localhost:8080/api/order` again.
   - Result: `Oops! Something went wrong, please order after some time!` (Fallback triggered)

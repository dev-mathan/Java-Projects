# E-Commerce Microservices

A small e-commerce backend built with Spring Boot and Spring Cloud. It shows service discovery, API gateway routing, REST calls between services and event-driven email notifications with Kafka.

## Services

| Service | Port | Responsibility |
|---|---|---|
| `eureka-server` | 8761 | Service registry |
| `api-gateway-service` | 8000 | Single entry point for product and order APIs |
| `product-service` | 8081 | Adds and lists products |
| `order-service` | 8082 | Places orders and publishes order events |
| `notification-service` | 8080 | Consumes order events and sends email |

## Architecture

```text
              Client
                |
                v
        API Gateway (8000) ----> Eureka Server (8761)
          |            |
          v            v
   Product Service  Order Service
       (8081) <---REST--- (8082)
                          |
                          v
                 Kafka topic: order-events
                          |
                          v
              Notification Service (8080)
                          |
                          v
                      Gmail SMTP
```

## Tech Stack

- Java 17
- Spring Boot 4.1.2
- Spring Cloud 2025.1.4 (Gateway, Netflix Eureka)
- Spring Data JPA and MySQL
- Apache Kafka
- Spring Mail
- Maven

## Project Structure

```text
Microservices-E-Com/
├── README.md
├── eureka-server/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/eureka_server/EurekaServerApplication.java
│       └── resources/application.properties
├── api-gateway-service/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/api_gateway_service/ApiGatewayServiceApplication.java
│       └── resources/application.properties
├── product-service/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/product_service/
│       │   ├── controller/ProductContoller.java
│       │   ├── entity/Product.java
│       │   ├── repository/ProductRepository.java
│       │   ├── service/ProductService.java
│       │   └── ProductServiceApplication.java
│       └── resources/application.properties
├── order-service/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/order_service/
│       │   ├── config/WebClientConfig.java
│       │   ├── controller/OrderController.java
│       │   ├── dto/
│       │   │   ├── OrderResponseDTO.java
│       │   │   └── ProductDto.java
│       │   ├── entity/Order.java
│       │   ├── producer/OrderEventProducer.java
│       │   ├── repository/OrderRepository.java
│       │   └── OrderServiceApplication.java
│       └── resources/application.properties
└── notification-service/
    ├── pom.xml
    └── src/main/
        ├── java/com/example/notification_service/
        │   ├── config/KafkaConfig.java
        │   ├── consumer/OrderEventConsumer.java
        │   ├── dto/OrderEvent.java
        │   ├── service/
        │   │   ├── EmailService.java
        │   │   └── NotificationService.java
        │   └── NotificationServiceApplication.java
        └── resources/application.properties
```

## How an Order Flows

1. The client sends an order to the gateway.
2. The order service fetches the product from the product service.
3. It calculates the total price and saves the order.
4. It publishes a message to the `order-events` Kafka topic.
5. The notification service reads the message and sends an email.

## Getting Started

### Prerequisites

- JDK 17 or later
- MySQL on `localhost:3306`
- Kafka on `localhost:9092`
- A Gmail account with an app password

### 1. Clone the repository

```bash
git clone https://github.com/dev-mathan/Java-Projects.git
cd Java-Projects/Microservices-E-Com
```

### 2. Start Kafka

With Docker:

```bash
docker run -d --name kafka -p 9092:9092 apache/kafka:latest
```

### 3. Set environment variables

Set these in each terminal that needs them (PowerShell):

```powershell
# For product-service and order-service
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_db_password"

# For notification-service
$env:MAIL_USERNAME="your_email@gmail.com"
$env:MAIL_PASSWORD="your_gmail_app_password"
```

The databases `product_db_m` and `order_db_m` are created automatically.

### 4. Install the notification service

The order service depends on the notification service module, so install it once first:

```powershell
cd notification-service
.\mvnw.cmd clean install "-DskipTests"
cd ..
```

### 5. Run the services

Open a separate terminal for each service and start them in this order:

1. `eureka-server`
2. `product-service`
3. `order-service`
4. `notification-service`
5. `api-gateway-service`

Inside each service folder, run:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS or Linux, use `./mvnw` in place of `.\mvnw.cmd`.

The Eureka dashboard is at `http://localhost:8761`.

## API Endpoints

All requests go through the gateway at `http://localhost:8000`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/products` | Add a product |
| GET | `/products` | List all products |
| GET | `/products/{id}` | Get a product by ID |
| POST | `/orders/placeorder` | Place an order |
| GET | `/orders` | List all orders |

### Add a product

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8000/products `
  -ContentType "application/json" `
  -Body '{"name":"Keyboard","price":999.0}'
```

### Place an order

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8000/orders/placeorder `
  -ContentType "application/json" `
  -Body '{"productId":1,"quantity":2}'
```

Sample response:

```json
{
  "orderId": 1,
  "productId": 1,
  "quantity": 2,
  "totalPrice": 1998.0,
  "productName": "Keyboard",
  "productPrice": 999.0
}
```

## Known Limitations

- The order service calls the product service at `localhost:8081` instead of using Eureka.
- Order emails are sent to the sender's own address, not to a customer.
- Kafka messages are plain text.
- There is no authentication, input validation or custom error handling.

## Planned Improvements

- Call the product service by its Eureka name with load balancing
- Remove the order service's dependency on the notification service
- Send structured JSON events
- Add customer details, error handling and security
- Add a Docker Compose setup and tests

## Author

**Mathan Ravi**

GitHub: [dev-mathan](https://github.com/dev-mathan)

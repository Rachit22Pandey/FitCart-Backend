# FitCart Backend — Spring Boot + JDBC + MySQL

FitCart is a fitness-focused multi-vendor e-commerce platform for buying and selling fitness products, including supplements, workout gear, and apparel. It supports three roles: **Buyer, Seller, and Admin**.

This backend is built using **Spring Boot, Spring JDBC (`JdbcTemplate`), and MySQL**, following a pure DAO architecture without Spring Data JPA or Hibernate.

---

## 1. Architecture

```text
HTTP Clients (Web Frontend / Postman / Mobile)
       |
       v
[ Controller Layer ]      (REST APIs, JSON serialization, status codes)
       |
       v
[ Service Layer ]         (Business logic, BCrypt hashing, transactions)
       |
       v
[ DAO / JDBC Layer ]      (JdbcTemplate, Parameterized SQL, RowMappers)
       |
       v
[ MySQL Database ]        (Database: fitcart)
```

### Package Structure

- `com.fitcart.backend.config`: Security and bean configuration.
- `com.fitcart.backend.controller`: REST controllers exposing API endpoints.
- `com.fitcart.backend.service`: Business logic and transactional services.
- `com.fitcart.backend.dao` and `impl`: JDBC interfaces and implementations.
- `com.fitcart.backend.model`: Domain models such as User, Product, Order, Payment, and Inventory.
- `com.fitcart.backend.dto`: Request and response data transfer objects.
- `com.fitcart.backend.exception`: Custom exceptions and centralized REST error handling.
- `com.fitcart.backend.servlet`: Servlet-based project information endpoint.

---

## 2. Technology Stack

- **Java:** 26.0.1
- **Spring Boot:** 4.1.1
- **Build Tool:** Apache Maven
- **Database:** MySQL 8
- **Persistence:** Spring JDBC (`JdbcTemplate`)
- **Security:** Spring Security and BCrypt password hashing
- **Validation:** Jakarta Bean Validation
- **Frontend:** HTML, CSS, JavaScript

---

## 3. Database Configuration

Database credentials are kept outside version control and should be supplied through environment variables or local configuration.

Default settings in `application.properties`:

```properties
spring.datasource.url=${SPRING_DATASOURCE_URL:jdbc:mysql://localhost:3306/fitcart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}
spring.datasource.username=${SPRING_DATASOURCE_USERNAME:root}
spring.datasource.password=${SPRING_DATASOURCE_PASSWORD:}
```

### Running with Local Credentials

**Option A: Environment Variable (PowerShell)**

```powershell
$env:SPRING_DATASOURCE_PASSWORD="YOUR_MYSQL_PASSWORD"
.\mvnw.cmd spring-boot:run
```

**Option B: Local Configuration**

Create an untracked `application-local.properties` file in `src/main/resources/`:

```properties
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

Ensure this file remains excluded from Git.

---

## 4. REST API Reference

### 4.1 Authentication and Users

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/register` | Register a Buyer or Seller account. Admin accounts are controlled separately. |
| POST | `/auth/login` | Authenticate using email and password. |
| GET | `/users` | Get all users (Admin). |
| GET | `/users/{id}` | Get user details by ID. |

Sample registration request:

```json
{
  "name": "Alex",
  "email": "alex@fit.com",
  "password": "secretPass",
  "role": "BUYER",
  "phone": "9876543210"
}
```

### 4.2 Categories

| Method | Endpoint | Description |
|---|---|---|
| GET | `/categories` | List all categories. |
| GET | `/categories/{id}` | Get category by ID. |
| POST | `/categories` | Create category (Admin). |
| PUT | `/categories/{id}` | Update category. |
| DELETE | `/categories/{id}` | Delete category. |

### 4.3 Products and Catalog

| Method | Endpoint | Description |
|---|---|---|
| GET | `/products` | List, filter, and search products. |
| GET | `/products/{id}` | Get product details and stock. |
| GET | `/products/seller/{sellerId}` | List products by seller. |
| POST | `/products` | Create product and initial stock (Seller/Admin). |
| PUT | `/products/{id}` | Update product information. |
| DELETE | `/products/{id}` | Delete product and inventory. |

Example product request:

```json
{
  "productName": "Whey Gold 2kg",
  "description": "Isolate Protein",
  "price": 59.99,
  "categoryId": 1,
  "sellerId": 2,
  "initialStock": 40
}
```

### 4.4 Inventory Management

| Method | Endpoint | Description |
|---|---|---|
| GET | `/inventory/product/{productId}` | Get current product stock. |
| PUT | `/inventory/product/{productId}` | Update stock quantity. |

### 4.5 Shopping Cart (Buyer)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/cart` | Add product to cart after stock validation. |
| GET | `/cart/{userId}` | Get buyer's cart and subtotals. |
| PUT | `/cart/{cartId}?quantity=3` | Update cart item quantity. |
| DELETE | `/cart/{cartId}` | Remove a cart item. |
| DELETE | `/cart/user/{userId}` | Clear buyer's cart. |

### 4.6 Wishlist (Buyer)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/wishlist` | Add product to wishlist. |
| GET | `/wishlist/{userId}` | Get saved products. |
| DELETE | `/wishlist/{wishlistId}` | Remove wishlist item. |
| DELETE | `/wishlist/user/{userId}/product/{productId}` | Remove product from wishlist. |

### 4.7 Addresses (Buyer)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/addresses` | Add shipping address. |
| GET | `/addresses/user/{userId}` | Get user's addresses. |
| GET | `/addresses/{id}` | Get address by ID. |
| PUT | `/addresses/{id}` | Update address. |
| DELETE | `/addresses/{id}` | Delete address. |

### 4.8 Orders and Simulated Payments

| Method | Endpoint | Description |
|---|---|---|
| POST | `/orders` | Place order through direct purchase or cart checkout. |
| GET | `/orders/{id}` | Get order details. |
| GET | `/orders/user/{userId}` | Get buyer's order history. |
| GET | `/orders/seller/{sellerId}` | Get orders containing seller's products. |
| GET | `/orders` | Get all platform orders (Admin). |
| PUT | `/orders/{id}/status` | Update order status. |

Example order request:

```json
{
  "userId": 1,
  "useCart": true,
  "paymentMethod": "UPI",
  "addressId": 1
}
```

**Payment Implementation:** FitCart uses simulated demonstration payments rather than a live payment gateway. Successful demonstration checkouts are recorded with the `DEMO_PAID` status and unique transaction tokens.

---

## 5. Build, Test and Run

Run these commands from the backend project directory.

**Compile the project:**

```powershell
.\mvnw.cmd clean compile
```

**Run automated tests:**

```powershell
.\mvnw.cmd test
```

**Start the application:**

```powershell
.\mvnw.cmd spring-boot:run
```

Once started, the application is available at:

`http://localhost:8080`

---

## 6. Security and Development Practices

- Passwords are hashed using BCrypt.
- Database access uses Spring JDBC and parameterized SQL queries.
- Role-based access control protects restricted operations.
- Resource authorization helps prevent unauthorized access to protected resources.
- Transactional services help maintain database consistency.
- Sensitive local configuration files are excluded from Git.

---

## 7. Project Repository

**GitHub:** https://github.com/Rachit22Pandey/FitCart-Backend

---

**FitCart — A Multi-Vendor Fitness E-Commerce Platform**
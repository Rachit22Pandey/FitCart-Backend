
package com.fitcart.backend.service;

import com.fitcart.backend.dao.*;
import com.fitcart.backend.dto.OrderItemDto;
import com.fitcart.backend.dto.PlaceOrderRequest;
import com.fitcart.backend.exception.BadRequestException;
import com.fitcart.backend.exception.ResourceNotFoundException;
import com.fitcart.backend.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class OrderService {

    private final OrderDao orderDao;
    private final OrderItemDao orderItemDao;
    private final PaymentDao paymentDao;
    private final ProductDao productDao;
    private final InventoryDao inventoryDao;
    private final CartDao cartDao;
    private final UserDao userDao;

    public OrderService(OrderDao orderDao,
                        OrderItemDao orderItemDao,
                        PaymentDao paymentDao,
                        ProductDao productDao,
                        InventoryDao inventoryDao,
                        CartDao cartDao,
                        UserDao userDao) {
        this.orderDao = orderDao;
        this.orderItemDao = orderItemDao;
        this.paymentDao = paymentDao;
        this.productDao = productDao;
        this.inventoryDao = inventoryDao;
        this.cartDao = cartDao;
        this.userDao = userDao;
    }

    @Transactional
    public Order placeOrder(PlaceOrderRequest request) {
        User user = userDao.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + request.getUserId()));

        List<OrderItemDto> itemsToOrder = new ArrayList<>();
        boolean fromCart = request.getUseCart();

        if (fromCart) {
            List<CartItem> cartItems = cartDao.findByUserId(user.getUserId());

            if (cartItems.isEmpty()) {
                throw new BadRequestException("Cannot place order: Cart is empty");
            }

            for (CartItem ci : cartItems) {
                itemsToOrder.add(new OrderItemDto(ci.getProductId(), ci.getQuantity()));
            }
        } else {
            if (request.getItems() == null || request.getItems().isEmpty()) {
                throw new BadRequestException("Order must contain at least one item");
            }
            itemsToOrder = request.getItems();
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        Map<Product, Integer> verifiedItems = new LinkedHashMap<>();

        for (OrderItemDto itemDto : itemsToOrder) {
            Product product = productDao.findById(itemDto.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with id: " + itemDto.getProductId()));

            int availableStock = inventoryDao.findByProductId(product.getProductId())
                    .map(Inventory::getStockQuantity)
                    .orElse(0);

            if (availableStock < itemDto.getQuantity()) {
                throw new BadRequestException(
                        "Insufficient stock for product '" + product.getProductName() +
                        "'. Available: " + availableStock +
                        ", requested: " + itemDto.getQuantity());
            }

            BigDecimal itemTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(itemDto.getQuantity()));

            totalAmount = totalAmount.add(itemTotal);
            verifiedItems.put(product, itemDto.getQuantity());
        }

        for (Map.Entry<Product, Integer> entry : verifiedItems.entrySet()) {
            int updated = inventoryDao.decreaseStock(
                    entry.getKey().getProductId(), entry.getValue());

            if (updated == 0) {
                throw new BadRequestException(
                        "Stock changed concurrently for '" +
                        entry.getKey().getProductName() + "'. Order aborted.");
            }
        }

        Order order = new Order();
        order.setUserId(user.getUserId());
        order.setTotalAmount(totalAmount);
        order.setStatus("CONFIRMED");

        Order savedOrder = orderDao.save(order);

        for (Map.Entry<Product, Integer> entry : verifiedItems.entrySet()) {
            OrderItem orderItem = new OrderItem(
                    null,
                    savedOrder.getOrderId(),
                    entry.getKey().getProductId(),
                    entry.getValue(),
                    entry.getKey().getPrice()
            );

            orderItemDao.save(orderItem);
        }

        String paymentMethod =
                (request.getPaymentMethod() != null &&
                 !request.getPaymentMethod().isBlank())
                ? request.getPaymentMethod().trim().toUpperCase()
                : "DEMO_CARD";

        String txnId = "DEMO-TXN-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Payment payment = new Payment(
                null,
                savedOrder.getOrderId(),
                paymentMethod,
                "DEMO_PAID",
                txnId,
                totalAmount,
                null
        );

        paymentDao.save(payment);

        if (fromCart) {
            cartDao.deleteByUserId(user.getUserId());
        }

        return getOrderById(savedOrder.getOrderId());
    }

    public Order getOrderById(Long orderId) {
        Order order = orderDao.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with id: " + orderId));

        order.setItems(orderItemDao.findByOrderId(orderId));
        order.setPayment(paymentDao.findByOrderId(orderId).orElse(null));

        return order;
    }

    public List<Order> getUserOrders(Long userId) {
        List<Order> orders = orderDao.findByUserId(userId);

        for (Order o : orders) {
            o.setItems(orderItemDao.findByOrderId(o.getOrderId()));
            o.setPayment(paymentDao.findByOrderId(o.getOrderId()).orElse(null));
        }

        return orders;
    }

    public List<Order> getSellerOrders(Long sellerId) {
        List<Order> orders = orderDao.findBySellerId(sellerId);

        for (Order o : orders) {
            o.setItems(orderItemDao.findByOrderId(o.getOrderId()));
            o.setPayment(paymentDao.findByOrderId(o.getOrderId()).orElse(null));
        }

        return orders;
    }

    public List<Order> getAllOrders() {
        List<Order> orders = orderDao.findAll();

        for (Order o : orders) {
            o.setItems(orderItemDao.findByOrderId(o.getOrderId()));
            o.setPayment(paymentDao.findByOrderId(o.getOrderId()).orElse(null));
        }

        return orders;
    }

    // Cancel an eligible order, restore stock and update demo payment status
    @Transactional
    public Order cancelOrder(Long orderId) {

        getOrderById(orderId); // Check that the order exists

        int cancelled = orderDao.cancelEligibleOrder(orderId);

        if (cancelled == 0) {
            throw new BadRequestException(
                    "Order cannot be cancelled. It may already be cancelled or shipped/delivered.");
        }

        List<OrderItem> items = orderItemDao.findByOrderId(orderId);

        if (items.isEmpty()) {
            throw new BadRequestException(
                    "Cannot cancel order because no order items were found.");
        }

        // Restore stock for every product in the order
        for (OrderItem item : items) {
            int restored = inventoryDao.increaseStock(
                    item.getProductId(), item.getQuantity());

            if (restored == 0) {
                throw new BadRequestException(
                        "Could not restore stock for product ID: " +
                        item.getProductId());
            }
        }

        // Update demonstration payment status
        int paymentUpdated = paymentDao.updateStatus(
                orderId, "DEMO_REFUNDED");

        if (paymentUpdated == 0) {
            throw new BadRequestException(
                    "Payment record not found. Order cancellation rolled back.");
        }

        return getOrderById(orderId);
    }

    @Transactional
    public Order updateOrderStatus(Long orderId, String newStatus) {
        getOrderById(orderId);

        String status = newStatus.trim().toUpperCase();

        if (!Arrays.asList(
                "PENDING", "CONFIRMED", "SHIPPED",
                "DELIVERED", "CANCELLED").contains(status)) {

            throw new BadRequestException(
                    "Invalid status: " + newStatus +
                    ". Allowed: PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED");
        }

        orderDao.updateStatus(orderId, status);

        return getOrderById(orderId);
    }
    @Transactional
public void updateOrderItemStatus(
        Long orderItemId,
        String newStatus,
        String sellerEmail) {

    String status = newStatus.trim().toUpperCase(Locale.ROOT);

    if (!Arrays.asList("CONFIRMED", "SHIPPED", "DELIVERED")
            .contains(status)) {
        throw new BadRequestException(
                "Invalid item status. Allowed: CONFIRMED, SHIPPED, DELIVERED");
    }

    User seller = userDao.findByEmail(sellerEmail)
            .orElseThrow(() ->
                    new ResourceNotFoundException("Seller not found"));

    if (!"SELLER".equalsIgnoreCase(seller.getRole())) {
        throw new BadRequestException("Only sellers can update item status");
    }

    int updated = orderItemDao.updateStatusForSeller(
            orderItemId,
            seller.getUserId(),
            status
    );

    if (updated == 0) {
        throw new BadRequestException(
                "Order item not found or it does not belong to you");
    }
}
}

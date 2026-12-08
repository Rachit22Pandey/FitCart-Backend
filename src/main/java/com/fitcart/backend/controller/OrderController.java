
package com.fitcart.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.fitcart.backend.dto.OrderStatusUpdateRequest;
import com.fitcart.backend.dto.PlaceOrderRequest;
import com.fitcart.backend.model.Order;
import com.fitcart.backend.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Place a new order
    @PostMapping
    @PreAuthorize("@resourceAuthorizationService.canAccessUser(#p0.userId, authentication)")
    public ResponseEntity<Order> placeOrder(
            @Valid @RequestBody PlaceOrderRequest request) {

        Order placedOrder = orderService.placeOrder(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(placedOrder);
    }

    // Get order by ID
    @GetMapping("/{id}")
    @PreAuthorize("@resourceAuthorizationService.canReadOrder(#p0, authentication)")
    public ResponseEntity<Order> getOrderById(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    // Get orders of a particular buyer
    @GetMapping("/user/{userId}")
    @PreAuthorize("@resourceAuthorizationService.canAccessUser(#p0, authentication)")
    public ResponseEntity<List<Order>> getUserOrders(
            @PathVariable("userId") Long userId) {

        return ResponseEntity.ok(orderService.getUserOrders(userId));
    }

    // Get orders associated with a seller
    @GetMapping("/seller/{sellerId}")
    @PreAuthorize("@resourceAuthorizationService.canAccessSellerOrders(#p0, authentication)")
    public ResponseEntity<List<Order>> getSellerOrders(
            @PathVariable("sellerId") Long sellerId) {

        return ResponseEntity.ok(orderService.getSellerOrders(sellerId));
    }

    // Get all orders - ADMIN only
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Order>> getAllOrders() {

        return ResponseEntity.ok(orderService.getAllOrders());
    }

    // Update individual order item status - SELLER only
    @PutMapping("/items/{itemId}/status")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<String> updateOrderItemStatus(
            @PathVariable("itemId") Long itemId,
            @Valid @RequestBody OrderStatusUpdateRequest request,
            Authentication authentication) {

        orderService.updateOrderItemStatus(
                itemId,
                request.getStatus(),
                authentication.getName()
        );

        return ResponseEntity.ok(
                "Order item status updated successfully");
    }

    // Update complete order status - ADMIN only
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Order> updateOrderStatus(
            @PathVariable("id") Long id,
            @Valid @RequestBody OrderStatusUpdateRequest request) {

        return ResponseEntity.ok(
                orderService.updateOrderStatus(id, request.getStatus()));
    }

    // Cancel an order
    @PutMapping("/{id}/cancel")
    @PreAuthorize("@resourceAuthorizationService.canCancelOrder(#p0, authentication)")
    public ResponseEntity<Order> cancelOrder(
            @PathVariable("id") Long id) {

        return ResponseEntity.ok(orderService.cancelOrder(id));
    }
}

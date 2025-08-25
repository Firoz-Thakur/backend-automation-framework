package com.automation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * POJO representing Order entity
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Order {
    
    @JsonProperty("id")
    private Long id;
    
    @JsonProperty("orderNumber")
    private String orderNumber;
    
    @JsonProperty("userId")
    private Long userId;
    
    @JsonProperty("status")
    private OrderStatus status;
    
    @JsonProperty("items")
    private List<OrderItem> items;
    
    @JsonProperty("shipping")
    private ShippingDetails shipping;
    
    @JsonProperty("payment")
    private PaymentDetails payment;
    
    @JsonProperty("subtotal")
    private BigDecimal subtotal;
    
    @JsonProperty("tax")
    private BigDecimal tax;
    
    @JsonProperty("shippingCost")
    private BigDecimal shippingCost;
    
    @JsonProperty("discount")
    private BigDecimal discount;
    
    @JsonProperty("total")
    private BigDecimal total;
    
    @JsonProperty("currency")
    private String currency;
    
    @JsonProperty("createdAt")
    private LocalDateTime createdAt;
    
    @JsonProperty("updatedAt")
    private LocalDateTime updatedAt;
    
    @JsonProperty("estimatedDelivery")
    private LocalDateTime estimatedDelivery;
    
    // Enum for Order Status
    public enum OrderStatus {
        PENDING,
        CONFIRMED,
        PROCESSING,
        SHIPPED,
        DELIVERED,
        CANCELLED,
        REFUNDED
    }
    
    // Nested OrderItem class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OrderItem {
        @JsonProperty("id")
        private Long id;
        
        @JsonProperty("productId")
        private Long productId;
        
        @JsonProperty("productName")
        private String productName;
        
        @JsonProperty("sku")
        private String sku;
        
        @JsonProperty("quantity")
        private Integer quantity;
        
        @JsonProperty("unitPrice")
        private BigDecimal unitPrice;
        
        @JsonProperty("totalPrice")
        private BigDecimal totalPrice;
        
        @JsonProperty("discountApplied")
        private BigDecimal discountApplied;
    }
    
    // Nested ShippingDetails class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ShippingDetails {
        @JsonProperty("method")
        private String method;
        
        @JsonProperty("address")
        private User.Address address;
        
        @JsonProperty("trackingNumber")
        private String trackingNumber;
        
        @JsonProperty("carrier")
        private String carrier;
        
        @JsonProperty("estimatedDays")
        private Integer estimatedDays;
    }
    
    // Nested PaymentDetails class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PaymentDetails {
        @JsonProperty("method")
        private String method;
        
        @JsonProperty("status")
        private PaymentStatus status;
        
        @JsonProperty("transactionId")
        private String transactionId;
        
        @JsonProperty("cardLast4")
        private String cardLast4;
        
        @JsonProperty("processedAt")
        private LocalDateTime processedAt;
        
        public enum PaymentStatus {
            PENDING,
            AUTHORIZED,
            CAPTURED,
            FAILED,
            REFUNDED
        }
    }
}

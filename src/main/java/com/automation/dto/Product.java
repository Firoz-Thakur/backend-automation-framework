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
 * POJO representing Product entity
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Product {
    
    @JsonProperty("id")
    private Long id;
    
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("description")
    private String description;
    
    @JsonProperty("price")
    private BigDecimal price;
    
    @JsonProperty("currency")
    private String currency;
    
    @JsonProperty("category")
    private Category category;
    
    @JsonProperty("brand")
    private String brand;
    
    @JsonProperty("sku")
    private String sku;
    
    @JsonProperty("stockQuantity")
    private Integer stockQuantity;
    
    @JsonProperty("isAvailable")
    private Boolean isAvailable;
    
    @JsonProperty("tags")
    private List<String> tags;
    
    @JsonProperty("images")
    private List<String> images;
    
    @JsonProperty("specifications")
    private List<Specification> specifications;
    
    @JsonProperty("rating")
    private Rating rating;
    
    @JsonProperty("createdAt")
    private LocalDateTime createdAt;
    
    @JsonProperty("updatedAt")
    private LocalDateTime updatedAt;
    
    // Nested Category class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Category {
        @JsonProperty("id")
        private Long id;
        
        @JsonProperty("name")
        private String name;
        
        @JsonProperty("parentId")
        private Long parentId;
    }
    
    // Nested Specification class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Specification {
        @JsonProperty("name")
        private String name;
        
        @JsonProperty("value")
        private String value;
        
        @JsonProperty("unit")
        private String unit;
    }
    
    // Nested Rating class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Rating {
        @JsonProperty("average")
        private BigDecimal average;
        
        @JsonProperty("count")
        private Integer count;
        
        @JsonProperty("distribution")
        private List<RatingDistribution> distribution;
    }
    
    // Nested RatingDistribution class
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RatingDistribution {
        @JsonProperty("stars")
        private Integer stars;
        
        @JsonProperty("count")
        private Integer count;
    }
}

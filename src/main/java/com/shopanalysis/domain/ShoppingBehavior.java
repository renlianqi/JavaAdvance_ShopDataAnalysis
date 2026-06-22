package com.shopanalysis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "shopping_behavior")
public class ShoppingBehavior {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id")
    private Long customerId;

    private Integer age;
    private String gender;

    @Column(name = "item_purchased")
    private String itemPurchased;

    private String category;

    @Column(name = "purchase_amount")
    private Double purchaseAmount;

    private String location;
    private String size;
    private String color;
    private String season;

    @Column(name = "review_rating")
    private Double reviewRating;

    @Column(name = "subscription_status")
    private String subscriptionStatus;

    @Column(name = "shipping_type")
    private String shippingType;

    @Column(name = "discount_applied")
    private Boolean discountApplied;

    @Column(name = "promo_code_used")
    private Boolean promoCodeUsed;

    @Column(name = "previous_purchases")
    private Integer previousPurchases;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "purchase_frequency")
    private String purchaseFrequency;

    public ShoppingBehavior() {
    }

    public ShoppingBehavior(Long customerId, Integer age, String gender, String itemPurchased, String category,
                            Double purchaseAmount, String location, String size, String color, String season,
                            Double reviewRating, String subscriptionStatus, String shippingType,
                            Boolean discountApplied, Boolean promoCodeUsed, Integer previousPurchases,
                            String paymentMethod, String purchaseFrequency) {
        this.customerId = customerId;
        this.age = age;
        this.gender = gender;
        this.itemPurchased = itemPurchased;
        this.category = category;
        this.purchaseAmount = purchaseAmount;
        this.location = location;
        this.size = size;
        this.color = color;
        this.season = season;
        this.reviewRating = reviewRating;
        this.subscriptionStatus = subscriptionStatus;
        this.shippingType = shippingType;
        this.discountApplied = discountApplied;
        this.promoCodeUsed = promoCodeUsed;
        this.previousPurchases = previousPurchases;
        this.paymentMethod = paymentMethod;
        this.purchaseFrequency = purchaseFrequency;
    }
}

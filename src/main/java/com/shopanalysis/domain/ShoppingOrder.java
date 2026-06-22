package com.shopanalysis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class ShoppingOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    private String season;

    @Column(name = "purchase_amount")
    private Double purchaseAmount;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "shipping_type")
    private String shippingType;

    @Column(name = "discount_applied")
    private Boolean discountApplied;

    @Column(name = "promo_code_used")
    private Boolean promoCodeUsed;

    @Column(name = "previous_purchases")
    private Integer previousPurchases;

    @Column(name = "purchase_frequency")
    private String purchaseFrequency;

    @Column(name = "review_rating")
    private Double reviewRating;

    public ShoppingOrder() {
    }

    public ShoppingOrder(Customer customer, Product product, String season, Double purchaseAmount, String paymentMethod,
                         String shippingType, Boolean discountApplied, Boolean promoCodeUsed,
                         Integer previousPurchases, String purchaseFrequency, Double reviewRating) {
        this.customer = customer;
        this.product = product;
        this.season = season;
        this.purchaseAmount = purchaseAmount;
        this.paymentMethod = paymentMethod;
        this.shippingType = shippingType;
        this.discountApplied = discountApplied;
        this.promoCodeUsed = promoCodeUsed;
        this.previousPurchases = previousPurchases;
        this.purchaseFrequency = purchaseFrequency;
        this.reviewRating = reviewRating;
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Product getProduct() {
        return product;
    }

    public String getSeason() {
        return season;
    }

    public Double getPurchaseAmount() {
        return purchaseAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getShippingType() {
        return shippingType;
    }

    public Boolean getDiscountApplied() {
        return discountApplied;
    }

    public Boolean getPromoCodeUsed() {
        return promoCodeUsed;
    }

    public Integer getPreviousPurchases() {
        return previousPurchases;
    }

    public String getPurchaseFrequency() {
        return purchaseFrequency;
    }

    public Double getReviewRating() {
        return reviewRating;
    }
}

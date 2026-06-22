package com.shopanalysis.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers")
public class Customer {
    @Id
    private Long id;

    private Integer age;
    private String gender;
    private String location;

    @Column(name = "subscription_status")
    private String subscriptionStatus;

    public Customer() {
    }

    public Customer(Long id, Integer age, String gender, String location, String subscriptionStatus) {
        this.id = id;
        this.age = age;
        this.gender = gender;
        this.location = location;
        this.subscriptionStatus = subscriptionStatus;
    }

    public Long getId() {
        return id;
    }

    public Integer getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public String getLocation() {
        return location;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }
}

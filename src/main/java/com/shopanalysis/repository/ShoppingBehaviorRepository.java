package com.shopanalysis.repository;

import com.shopanalysis.domain.ShoppingBehavior;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingBehaviorRepository extends JpaRepository<ShoppingBehavior, Long> {
}

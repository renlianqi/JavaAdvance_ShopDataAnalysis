package com.shopanalysis.repository;

import com.shopanalysis.domain.ShoppingOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingOrderRepository extends JpaRepository<ShoppingOrder, Long> {
}

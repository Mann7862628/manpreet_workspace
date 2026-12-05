package com.ecommerce.inventory.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ecommerce.inventory.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsBySlug(String slug);
}

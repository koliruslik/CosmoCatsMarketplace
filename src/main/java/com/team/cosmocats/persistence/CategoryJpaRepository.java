package com.team.cosmocats.persistence;

import com.team.cosmocats.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryJpaRepository extends JpaRepository<Category, Long> {
}

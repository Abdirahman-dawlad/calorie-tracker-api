package com.example.calorietracker.repository;

import com.example.calorietracker.model.Meal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long> {
    List<Meal> findByOwnerIdAndCreatedAtBetweenOrderByCreatedAtDesc(Long ownerId, Instant from, Instant to);
}

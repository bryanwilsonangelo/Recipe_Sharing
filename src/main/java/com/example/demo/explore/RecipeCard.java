package com.example.demo.explore;

import java.time.LocalDateTime;
import java.util.List;

public record RecipeCard(
        int id,
        String title,
        String description,
        String photoPath,
        String authorName,
        LocalDateTime createdAt,
        List<CategoryTag> categories) {
}
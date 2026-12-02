package com.example.demo.explore;

import java.time.LocalDateTime;
import java.util.List

public record RecipeCard(
        int id,                      
        String title, 
        //description boleh dikosongkan              
        String description,
        //foto path boleh dikosongkan         
        String photoPath,            
        String authorName,           
        LocalDateTime createdAt,     
        List<CategoryTag> categories) {
            
        }

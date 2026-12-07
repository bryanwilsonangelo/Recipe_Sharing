package com.example.demo.user;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Recipe {
    private int idrec;
    private String title;
    private String shortDescription;
    private String instruction;
    private String photoPath;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private int idusr;
    private String authorName;
    private List<Category> categories = new ArrayList<>();

    public Recipe() {}

    public int getIdrec() { return idrec; }
    public void setIdrec(int idrec) { this.idrec = idrec; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }

    public String getInstruction() { return instruction; }
    public void setInstruction(String instruction) { this.instruction = instruction; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public int getIdusr() { return idusr; }
    public void setIdusr(int idusr) { this.idusr = idusr; }

    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }

    public List<Category> getCategories() { return categories; }
    public void setCategories(List<Category> categories) { this.categories = categories; }
}
package com.example.demo.user;

public class User {
    private int idusr;
    private String username;
    private String fullName;
    private String password;
    private String role;

    public User() {}

    public User(int idusr, String username, String fullName, String password, String role) {
        this.idusr = idusr;
        this.username = username;
        this.fullName = fullName;
        this.password = password;
        this.role = role;
    }

    public int getIdusr() { return idusr; }
    public void setIdusr(int idusr) { this.idusr = idusr; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
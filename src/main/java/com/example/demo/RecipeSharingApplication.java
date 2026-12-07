package com.example.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class RecipeSharingApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecipeSharingApplication.class, args);
    }

    @Bean
    public CommandLineRunner syncDummyPasswords(JdbcTemplate jdbcTemplate) {
        return args -> {
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            String placeholder = "$2a$10$7EqJtq98hPqEX7fNZaFWoOHi71dM7G2t7j5i6J2Q8q5w5z5y5x5w5";

            jdbcTemplate.update(
                "UPDATE users SET password = ? WHERE password = ? AND role = 'ADMIN'",
                encoder.encode("admin123"), placeholder
            );

            jdbcTemplate.update(
                "UPDATE users SET password = ? WHERE password = ? AND role = 'USER'",
                encoder.encode("user123"), placeholder
            );
        };
    }
}
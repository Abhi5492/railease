package com.abhishek.railease.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS = Cross-Origin Resource Sharing.
 *
 * THE PROBLEM this solves (your first real lesson):
 *   The browser considers "http://localhost:5173" (React/Vite dev server) and
 *   "http://localhost:8080" (Spring Boot) to be DIFFERENT ORIGINS (different port).
 *   For security, a browser blocks JavaScript on one origin from reading responses
 *   from another origin UNLESS that other origin explicitly opts in with CORS headers.
 *
 *   So without this config, your React fetch() will fail with a CORS error in the
 *   console, even though the backend is running fine. The request reaches the server,
 *   but the browser refuses to hand the response to your JS.
 *
 * THE FIX:
 *   We tell Spring: for /api/**, allow requests coming from the React dev server.
 *
 * NOTE: this is a DEV convenience. In production you'd serve the built React files
 * from the same origin (or a known domain) and tighten these rules.
 */
@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("http://localhost:5173")   // Vite's default dev port
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true);
            }
        };
    }
}

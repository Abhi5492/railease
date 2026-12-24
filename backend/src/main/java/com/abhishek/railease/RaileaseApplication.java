package com.abhishek.railease;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The entry point of the whole backend.
 *
 * @SpringBootApplication turns on three things at once:
 *   - @Configuration        (this class can define beans)
 *   - @EnableAutoConfiguration (Spring Boot wires up Tomcat, JSON, etc. based on the jars present)
 *   - @ComponentScan        (Spring scans this package and sub-packages for @RestController, @Service, ...)
 *
 * Because scanning starts HERE, every other class must live under
 * com.abhishek.railease.* to be discovered. That is why package layout matters.
 */
@SpringBootApplication
public class RaileaseApplication {

    public static void main(String[] args) {
        SpringApplication.run(RaileaseApplication.class, args);
    }
}

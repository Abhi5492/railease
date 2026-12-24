package com.abhishek.railease.health;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.logging.Logger;

/**
 * Our very first endpoint. This is the "does the backend work?" probe that the
 * React app will call to prove the two halves are connected.
 *
 * @RestController   = @Controller + @ResponseBody. It means: this class handles
 *                     HTTP requests, and whatever a method returns is serialized
 *                     straight to the response body (here, as JSON).
 * @RequestMapping   = a common URL prefix for every method in this class.
 *
 * A GET to /api/health returns {"status":"UP","service":"RailEase backend"}.
 * Spring converts the Map to JSON automatically (via Jackson, pulled in by starter-web).
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        System.out.println("hello call is reaching backend");
        return Map.of(
                "status", "UP",
                "service", "RailEase backend"
        );
    }
}

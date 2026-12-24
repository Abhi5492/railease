package com.abhishek.railease.health;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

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

    // SLF4J logger instead of System.out: has levels, timestamps, and can be turned off per class.
    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    @GetMapping("/health")
    public Map<String, String> health() {
        log.debug("Health check called");
        return Map.of(
                "status", "UP",
                "service", "RailEase backend"
        );
    }
}

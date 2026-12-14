package com.admitflow.health;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Fixed platform endpoint GET /api/v1/health (BRD Annexure A.3).
 * Plain JSON by design (see docs/design/api-conventions.md §7.10): {"status":"UP"} when the database answers,
 * otherwise 503 {"status":"DOWN"}. Never exposes tenant or applicant data.
 */
@Tag(name = "Health", description = "Platform health check (fixed endpoint)")
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Operation(summary = "Health check", description = "Returns UP when the API and its database are reachable. Public.")
    @ApiResponse(responseCode = "200", description = "{\"status\":\"UP\"}")
    @ApiResponse(responseCode = "503", description = "{\"status\":\"DOWN\"}: database unreachable")
    @GetMapping
    public ResponseEntity<Map<String, String>> health() {
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "UP"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(503).body(Map.of("status", "DOWN"));
        }
    }
}

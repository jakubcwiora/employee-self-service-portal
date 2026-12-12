package pl.zpo.dashboard.common;

import java.time.Instant;

public record HealthResponse(String status, Instant timestamp) {
}
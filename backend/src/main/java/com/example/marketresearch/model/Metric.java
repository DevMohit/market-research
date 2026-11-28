package com.example.marketresearch.model;

import java.time.Instant;

public record Metric(Double value, String unit, String status, String source, Instant asOf, String message) {
    public static Metric unavailable(String unit, String source, String message) {
        return new Metric(null, unit, "UNAVAILABLE", source, null, message);
    }
    public static Metric available(Double value, String unit, String source, Instant asOf) {
        return value == null ? unavailable(unit, source, "Not returned by provider") : new Metric(value, unit, "AVAILABLE", source, asOf, null);
    }
}

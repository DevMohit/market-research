package com.example.marketresearch.model;

import java.time.Instant;
import java.util.Map;

public record Dashboard(String symbol, Instant asOf, String provider, String status, Map<String, Metric> metrics, Outlook outlook, String disclaimer) { }

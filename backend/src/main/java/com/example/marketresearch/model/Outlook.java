package com.example.marketresearch.model;

import java.util.List;

public record Outlook(String direction, Double probability, String horizon, int score, String explanation, List<String> signals) { }

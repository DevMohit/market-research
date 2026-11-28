package com.example.marketresearch.service;

import com.example.marketresearch.model.Metric;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class PredictionServiceTest {
    private final PredictionService service=new PredictionService();
    @Test void returnsInsufficientDataWhenMetricsUnavailable(){
        var result=service.evaluate(Map.of("spotChangePct",Metric.unavailable("%","test","missing")));
        assertEquals("INSUFFICIENT_DATA",result.direction()); assertNull(result.probability());
    }
    @Test void explainsAvailableSpotSignal(){
        var result=service.evaluate(Map.of("spotChangePct",Metric.available(0.3,"%","test",java.time.Instant.now())));
        assertEquals("BULLISH",result.direction()); assertFalse(result.signals().isEmpty());
    }
}

package com.example.marketresearch.api;

import com.example.marketresearch.config.UpstoxProperties;
import com.example.marketresearch.model.Dashboard;
import com.example.marketresearch.service.DashboardService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1")
public class DashboardController {
    private final DashboardService service;
    private final UpstoxProperties properties;
    public DashboardController(DashboardService service,UpstoxProperties properties){this.service=service;this.properties=properties;}
    @GetMapping("/dashboard") public Dashboard dashboard(@RequestParam(defaultValue="NIFTY") String symbol){return service.dashboard(symbol);}
    @GetMapping("/status") public Map<String,Object> status(){return Map.of("provider","Upstox","configured",properties.getAccessToken()!=null&&!properties.getAccessToken().isBlank(),"pollIntervalMs",properties.getPollIntervalMs(),"streaming","SSE snapshots over REST polling; Upstox binary WebSocket feed is not enabled");}
    @GetMapping("/predictions") public Object predictions(@RequestParam(defaultValue="NIFTY") String symbol){return service.predictions(symbol);}
    @GetMapping("/history") public JsonNode candles(@RequestParam(defaultValue="NIFTY") String symbol,@RequestParam(defaultValue="1minute") String interval,@RequestParam String to,@RequestParam String from){
        LocalDate.parse(to); LocalDate.parse(from);
        if(!to.matches("\\d{4}-\\d{2}-\\d{2}")||!from.matches("\\d{4}-\\d{2}-\\d{2}")) throw new IllegalArgumentException("Dates must use yyyy-MM-dd");
        return service.candles(symbol,interval,to,from);
    }
    @GetMapping(value="/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam(defaultValue="NIFTY") String symbol){
        SseEmitter emitter=new SseEmitter(0L);
        var executor=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"market-sse");t.setDaemon(true);return t;});
        Runnable send=()->{try{emitter.send(SseEmitter.event().name("dashboard").data(service.dashboard(symbol)));}catch(Exception e){emitter.completeWithError(e);executor.shutdown();}};
        send.run(); executor.scheduleAtFixedRate(send,Math.max(5000,properties.getPollIntervalMs()),Math.max(5000,properties.getPollIntervalMs()),TimeUnit.MILLISECONDS);
        emitter.onCompletion(executor::shutdown); emitter.onTimeout(executor::shutdown);
        return emitter;
    }
}

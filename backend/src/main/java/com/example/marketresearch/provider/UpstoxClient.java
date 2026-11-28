package com.example.marketresearch.provider;

import com.example.marketresearch.config.UpstoxProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriUtils;
import java.nio.charset.StandardCharsets;

@Component
public class UpstoxClient {
    private final RestClient rest;
    private final UpstoxProperties properties;
    public UpstoxClient(RestClient.Builder builder, UpstoxProperties properties) {
        this.properties=properties;
        this.rest=builder.baseUrl(properties.getBaseUrl()).build();
    }
    public boolean configured(){return properties.getAccessToken()!=null && !properties.getAccessToken().isBlank();}
    public String instrumentKey(String symbol){ return "BANKNIFTY".equalsIgnoreCase(symbol) ? properties.getBankniftyInstrumentKey() : properties.getNiftyInstrumentKey(); }
    public String vixKey(){return properties.getVixInstrumentKey();}
    public String futuresKey(){return properties.getFuturesInstrumentKey();}
    public String expiry(){return properties.getExpiryDate();}
    public long pollIntervalMs(){return properties.getPollIntervalMs();}
    public JsonNode quotes(String keys){
        return get("/v2/market-quote/quotes?instrument_key="+encode(keys));
    }
    public JsonNode optionChain(String underlying, String expiry){
        return get("/v2/option/chain?instrument_key="+encode(underlying)+"&expiry_date="+encode(expiry));
    }
    public JsonNode candles(String key, String interval, String to, String from){
        return get("/v2/historical-candle/"+encode(key)+"/"+encode(interval)+"/"+encode(to)+"/"+encode(from));
    }
    private JsonNode get(String uri){
        if(!configured()) throw new IllegalStateException("Upstox access token is not configured");
        try {
            return rest.get().uri(uri).header(HttpHeaders.AUTHORIZATION,"Bearer "+properties.getAccessToken()).header("Accept","application/json").retrieve().body(JsonNode.class);
        } catch(RestClientResponseException e) {
            // Avoid forwarding upstream response bodies, which may contain sensitive details.
            throw new IllegalStateException("Upstox request failed (HTTP "+e.getStatusCode().value()+")");
        }
    }
    private String encode(String v){return UriUtils.encodeQueryParam(v, StandardCharsets.UTF_8);}
}

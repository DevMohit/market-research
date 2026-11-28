package com.example.marketresearch.service;

import com.example.marketresearch.model.*;
import com.example.marketresearch.provider.UpstoxClient;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DashboardService {
    private static final Logger log= LoggerFactory.getLogger(DashboardService.class);
    private static final String DISCLAIMER="Analytics only, not investment advice. Market risk is substantial; predictions are uncertain.";
    private final UpstoxClient client;
    private final PredictionService predictions;
    private final Map<String,List<Dashboard>> history=new ConcurrentHashMap<>();
    public DashboardService(UpstoxClient client, PredictionService predictions){this.client=client;this.predictions=predictions;}
    public Dashboard dashboard(String requested){
        String symbol="BANKNIFTY".equalsIgnoreCase(requested)?"BANKNIFTY":"NIFTY";
        Instant now=Instant.now();
        Map<String,Metric> metrics=new LinkedHashMap<>();
        String underlying=client.instrumentKey(symbol);
        String source="Upstox market quote";
        JsonNode quote=null;
        if(!client.configured()) {
            metrics.put("spot",Metric.unavailable("index points",source,"Server-side Upstox token is not configured"));
            metrics.put("indiaVix",Metric.unavailable("index points",source,"Server-side Upstox token is not configured"));
            metrics.put("futures",Metric.unavailable("price",source,"No token or futures instrument configured"));
        } else {
            String keys=underlying;
            if(client.vixKey()!=null&&!client.vixKey().isBlank()) keys += ","+client.vixKey();
            if(client.futuresKey()!=null&&!client.futuresKey().isBlank()) keys += ","+client.futuresKey();
            try {
                quote=client.quotes(keys);
                JsonNode spotNode=findQuote(quote,underlying);
                Double spot=num(spotNode,"last_price");
                metrics.put("spot",Metric.available(spot,"index points",source,now));
                metrics.put("spotChangePct",Metric.available(changePct(spotNode),"%",source,now));
                metrics.put("volume",Metric.available(num(spotNode,"volume"),"contracts/shares",source,now));
                JsonNode vix=findQuote(quote,client.vixKey());
                metrics.put("indiaVix",Metric.available(num(vix,"last_price"),"index points",source,now));
                JsonNode fut=findQuote(quote,client.futuresKey());
                metrics.put("futures",Metric.available(num(fut,"last_price"),"price",source,now));
            } catch(Exception e){
                log.warn("Market quote unavailable for {}: {}",symbol,e.getMessage());
                metrics.putIfAbsent("spot",Metric.unavailable("index points",source,e.getMessage()));
                metrics.putIfAbsent("spotChangePct",Metric.unavailable("%",source,"Quote unavailable"));
                metrics.putIfAbsent("volume",Metric.unavailable("contracts/shares",source,"Quote unavailable"));
                metrics.putIfAbsent("indiaVix",Metric.unavailable("index points",source,e.getMessage()));
                metrics.putIfAbsent("futures",Metric.unavailable("price",source,"Not configured or quote unavailable"));
            }
        }
        addOptionMetrics(metrics,symbol,underlying,now);
        metrics.put("supportResistance",Metric.unavailable("index points", "Not provided by Upstox", "No support/resistance methodology configured"));
        metrics.put("breadth",Metric.unavailable("advances/declines", "Not provided by Upstox", "Requires a configured instrument universe or external provider"));
        metrics.put("fiiDii",Metric.unavailable("net flow", "External provider required", "No direct flow source configured"));
        Outlook outlook=predictions.evaluate(metrics);
        long available=metrics.values().stream().filter(m->"AVAILABLE".equals(m.status())).count();
        Dashboard result=new Dashboard(symbol,now,"Upstox",available==0?"UNAVAILABLE":available<metrics.size()?"PARTIAL":"AVAILABLE",metrics,outlook,DISCLAIMER);
        history.computeIfAbsent(symbol,k->Collections.synchronizedList(new ArrayList<>())).add(result);
        List<Dashboard> h=history.get(symbol); if(h.size()>200) h.remove(0);
        return result;
    }
    private void addOptionMetrics(Map<String,Metric> metrics,String symbol,String key,Instant now){
        String source="Upstox option chain";
        if(!client.configured()||client.expiry()==null||client.expiry().isBlank()){
            String reason=!client.configured()?"Server-side Upstox token is not configured":"Configure UPSTOX_EXPIRY_DATE (yyyy-MM-dd)";
            for(String name:List.of("pcr","callOi","putOi","oiChange","iv","delta","gamma","theta","vega")) metrics.put(name,Metric.unavailable("",source,reason));
            return;
        }
        try{
            JsonNode root=client.optionChain(key,client.expiry()); JsonNode data=root.path("data");
            if(!data.isArray()) { for(String n:List.of("pcr","callOi","putOi","oiChange","iv","delta","gamma","theta","vega")) metrics.put(n,Metric.unavailable("",source,"Option-chain response has no data array")); return; }
            double calls=0,puts=0,change=0; int count=0; double ivSum=0;int ivN=0;
            for(JsonNode row:data){
                JsonNode call=row.path("call_options").path("market_data"), put=row.path("put_options").path("market_data");
                calls+=value(call,"oi"); puts+=value(put,"oi");
                change+=value(call,"oi")-value(call,"prev_oi")+value(put,"oi")-value(put,"prev_oi"); count++;
                Double c=num(row.path("call_options").path("option_greeks"),"iv");
                Double p=num(row.path("put_options").path("option_greeks"),"iv");
                if(c!=null){ivSum+=c;ivN++;} if(p!=null){ivSum+=p;ivN++;}
            }
            metrics.put("callOi",Metric.available(calls,"contracts",source,now)); metrics.put("putOi",Metric.available(puts,"contracts",source,now));
            metrics.put("oiChange",Metric.available(change,"contracts",source,now)); metrics.put("pcr",Metric.available(calls==0?null:puts/calls,"ratio",source,now));
            metrics.put("iv",Metric.available(ivN==0?null:ivSum/ivN,"provider units",source,now));
            for(String greek:List.of("delta","gamma","theta","vega")) metrics.put(greek,Metric.unavailable("provider units",source,"Greeks are contract-specific; see option chain details (not aggregated)"));
        }catch(Exception e){
            log.warn("Option chain unavailable for {}: {}",symbol,e.getMessage());
            for(String name:List.of("pcr","callOi","putOi","oiChange","iv","delta","gamma","theta","vega")) metrics.put(name,Metric.unavailable("",source,e.getMessage()));
        }
    }
    public List<Dashboard> predictions(String symbol){return List.copyOf(history.getOrDefault("BANKNIFTY".equalsIgnoreCase(symbol)?"BANKNIFTY":"NIFTY",List.of()));}
    public JsonNode candles(String symbol,String interval,String to,String from){return client.candles(client.instrumentKey(symbol),interval,to,from);}
    private JsonNode findQuote(JsonNode root,String key){
        if(key==null||key.isBlank()||root==null)return null;
        JsonNode data=root.path("data"); if(data.has(key)) return data.path(key);
        Iterator<Map.Entry<String,JsonNode>> it=data.fields(); while(it.hasNext()){var e=it.next(); if(e.getKey().equalsIgnoreCase(key)||e.getKey().contains(key.substring(key.indexOf('|')+1)))return e.getValue();}
        return null;
    }
    private Double changePct(JsonNode n){Double l=num(n,"last_price"); Double c=num(n==null?null:n.path("ohlc"),"close");return l==null||c==null||c==0?null:(l-c)*100/c;}
    private Double num(JsonNode n,String key){if(n==null||n.isMissingNode()||n.isNull()||!n.has(key)||!n.get(key).isNumber())return null;return n.get(key).asDouble();}
    private double value(JsonNode n,String key){Double d=num(n,key);return d==null?0:d;}
}

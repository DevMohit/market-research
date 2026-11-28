package com.example.marketresearch.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "upstox")
public class UpstoxProperties {
    private String baseUrl = "https://api.upstox.com";
    private String accessToken = "";
    private String niftyInstrumentKey = "NSE_INDEX|Nifty 50";
    private String bankniftyInstrumentKey = "NSE_INDEX|Nifty Bank";
    private String vixInstrumentKey = "NSE_INDEX|India VIX";
    private String futuresInstrumentKey = "";
    private String expiryDate = "";
    private long pollIntervalMs = 15000;
    public String getBaseUrl(){return baseUrl;} public void setBaseUrl(String v){baseUrl=v;}
    public String getAccessToken(){return accessToken;} public void setAccessToken(String v){accessToken=v;}
    public String getNiftyInstrumentKey(){return niftyInstrumentKey;} public void setNiftyInstrumentKey(String v){niftyInstrumentKey=v;}
    public String getBankniftyInstrumentKey(){return bankniftyInstrumentKey;} public void setBankniftyInstrumentKey(String v){bankniftyInstrumentKey=v;}
    public String getVixInstrumentKey(){return vixInstrumentKey;} public void setVixInstrumentKey(String v){vixInstrumentKey=v;}
    public String getFuturesInstrumentKey(){return futuresInstrumentKey;} public void setFuturesInstrumentKey(String v){futuresInstrumentKey=v;}
    public String getExpiryDate(){return expiryDate;} public void setExpiryDate(String v){expiryDate=v;}
    public long getPollIntervalMs(){return pollIntervalMs;} public void setPollIntervalMs(long v){pollIntervalMs=v;}
}

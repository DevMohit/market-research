package com.example.marketresearch.service;

import com.example.marketresearch.model.Metric;
import com.example.marketresearch.model.Outlook;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PredictionService {
    public Outlook evaluate(Map<String,Metric> metrics){
        int score=0; List<String> signals=new ArrayList<>();
        Metric move=metrics.get("spotChangePct");
        if(valid(move)&&Math.abs(move.value())>=0.15){int s=move.value()>0?1:-1;score+=s*2;signals.add("Spot move from quote close: "+String.format("%.2f%%",move.value()));}
        Metric pcr=metrics.get("pcr");
        if(valid(pcr)){if(pcr.value()>1.05){score++;signals.add("PCR above 1.05 (contrarian context; weak heuristic)");}else if(pcr.value()<0.95){score--;signals.add("PCR below 0.95 (contrarian context; weak heuristic)");}}
        if(signals.isEmpty())return new Outlook("INSUFFICIENT_DATA",null,"intraday",score,"Insufficient valid signals. No directional view generated.",List.of());
        String direction=score>0?"BULLISH":score<0?"BEARISH":"NEUTRAL";
        double probability=Math.min(0.65,0.50+Math.abs(score)*0.04);
        String explanation="Transparent heuristic, not calibrated; conflicting or sparse inputs reduce reliability.";
        return new Outlook(direction,probability,"intraday",score,explanation,List.copyOf(signals));
    }
    private boolean valid(Metric m){return m!=null&&"AVAILABLE".equals(m.status())&&m.value()!=null&&Double.isFinite(m.value());}
}

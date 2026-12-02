package ni.ecosim;

import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class SimulationEngine {
    public static final int VERSION = 1;
    private static final Set<String> PROFILES = Set.of("INDIVIDUAL","INSTITUTION","COMPANY");
    public record Request(String model, String profile, Map<String,Double> inputs) {}
    public record Result(String model, String profile, int version, Map<String,Double> inputs, Map<String,Double> outputs) {}
    public Result calculate(Request request) {
        if (request == null || request.model() == null || request.profile() == null ||
                !PROFILES.contains(request.profile()) || request.inputs() == null)
            throw new IllegalArgumentException("Modelo, perfil y entradas requeridos.");
        var p = new Parameters(request.inputs());
        Map<String,Double> out = new LinkedHashMap<>();
        switch(request.model()) {
            case "water" -> {
                double area=p.get("area"), rain=p.get("rain"), efficiency=p.rate("efficiency"), tariff=p.get("tariff");
                double liters=area*rain*efficiency;
                out.put("liters",liters); out.put("cubicMeters",liters/1000);
                out.put("potentialSaving",liters/1000*tariff);
            }
            case "energy" -> {
                double n=p.count("devices"), oldW=p.get("oldWatts"), newW=p.get("newWatts"),
                        hours=p.bounded("hours",24), days=p.boundedCount("days",31), tariff=p.get("tariff");
                double old=n*oldW*hours*days/1000, proposed=n*newW*hours*days/1000;
                out.put("currentKwh",old); out.put("proposedKwh",proposed);
                out.put("savedKwh",old-proposed); out.put("saving",(old-proposed)*tariff);
            }
            case "recycling" -> {
                double total=p.count("people")*p.get("kgPerPerson")*p.boundedCount("days",31);
                double recovered=total*p.rate("recovery");
                out.put("totalKg",total); out.put("recoveredKg",recovered); out.put("remainingKg",total-recovered);
            }
            case "compost" -> {
                double organic=p.get("dailyKg")*p.boundedCount("days",31);
                out.put("organicKg",organic); out.put("compostKg",organic*p.rate("yield"));
            }
            case "forest" -> {
                double survivors=p.count("trees")*p.rate("survival");
                out.put("expectedTrees",survivors);
                out.put("hypotheticalCo2Kg",survivors*p.get("kgPerTreeYear")*p.boundedCount("years",100));
            }
            case "carbon" -> {
                double base=p.get("dailyKm")*p.boundedCount("days",31)*p.get("factor");
                double saved=base*p.rate("reduction");
                out.put("currentCo2e",base); out.put("proposedCo2e",base-saved); out.put("avoidedCo2e",saved);
            }
            case "business" -> {
                double electricity=p.get("kwh")*p.get("electricFactor"), fuel=p.get("fuelLiters")*p.get("fuelFactor");
                double base=electricity+fuel;
                double proposed=electricity*(1-p.rate("electricReduction"))+fuel*(1-p.rate("fuelReduction"));
                out.put("scope1Kg",fuel); out.put("scope2Kg",electricity);
                out.put("currentCo2e",base); out.put("proposedCo2e",proposed); out.put("avoidedCo2e",base-proposed);
                out.put("annualAvoidedCo2e",(base-proposed)*12);
            }
            case "investment" -> {
                double cost=p.get("investment"), net=p.get("monthlySaving")-p.get("maintenance");
                out.put("netMonthly",net); out.put("netAnnual",net*12); out.put("firstYearBalance",net*12-cost);
                if(net>0) out.put("paybackMonths",cost/net);
            }
            case "plan" -> {
                double electricity=p.get("savedKwh"), water=p.get("savedWaterM3"), fuel=p.get("savedFuelLiters");
                double eMonths=p.boundedCount("electricMonths",12), wMonths=p.boundedCount("waterMonths",12), fMonths=p.boundedCount("fuelMonths",12);
                double eTariff=p.get("electricTariff"), wTariff=p.get("waterTariff"), fTariff=p.get("fuelPrice");
                double cost=p.get("investment"), maintenance=p.get("maintenance");
                double eFactor=p.get("electricFactor"), fFactor=p.get("fuelFactor");
                double annualE=electricity*eMonths,annualW=water*wMonths,annualF=fuel*fMonths;
                double gross=annualE*eTariff+annualW*wTariff+annualF*fTariff,net=gross-maintenance*12;
                out.put("annualSavedKwh",annualE);out.put("annualSavedWaterM3",annualW);out.put("annualSavedFuelLiters",annualF);
                out.put("annualElectricCo2e",annualE*eFactor);out.put("annualFuelCo2",annualF*fFactor);
                out.put("grossActiveMonth",electricity*eTariff+water*wTariff+fuel*fTariff);
                out.put("grossAnnual",gross);out.put("netAnnual",net);out.put("netMonthly",net/12);
                out.put("firstYearBalance",net-cost);if(net>0)out.put("paybackMonths",12*cost/net);
            }
            default -> throw new IllegalArgumentException("Modelo no reconocido.");
        }
        if (!p.used.equals(request.inputs().keySet())) throw new IllegalArgumentException("Entradas adicionales no permitidas.");
        if(out.values().stream().anyMatch(v -> !Double.isFinite(v))) throw new IllegalArgumentException("Resultado fuera de rango.");
        return new Result(request.model(),request.profile(),VERSION,Map.copyOf(request.inputs()),out);
    }
    private static class Parameters {
        final Map<String,Double> data;
        final Set<String> used=new HashSet<>();
        Parameters(Map<String,Double> data){this.data=data;}
        double get(String key){return bounded(key,1_000_000_000);}
        double bounded(String key,double max) {
            used.add(key); Double value=data.get(key);
            if(value==null || !Double.isFinite(value) || value<0 || value>max)
                throw new IllegalArgumentException("Valor inválido para "+key+". Rango: 0 a "+max);
            return value;
        }
        double rate(String key){return bounded(key,100)/100;}
        double count(String key){return boundedCount(key,1_000_000_000);}
        double boundedCount(String key,double max){
            double value=bounded(key,max);
            if(value!=Math.floor(value)) throw new IllegalArgumentException("Se requiere un entero en "+key);
            return value;
        }
    }
}

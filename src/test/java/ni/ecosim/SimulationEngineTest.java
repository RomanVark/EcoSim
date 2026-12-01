package ni.ecosim;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SimulationEngineTest {
    final SimulationEngine engine=new SimulationEngine();
    Map<String,Double> calc(String model,Map<String,Double> inputs){
        return engine.calculate(new SimulationEngine.Request(model,"INDIVIDUAL",inputs)).outputs();
    }
    @Test void water(){
        var r=calc("water",Map.of("area",70d,"rain",150d,"efficiency",80d,"tariff",25d));
        assertEquals(8400d,r.get("liters"),0.0001);
        assertEquals(210d,r.get("potentialSaving"),0.0001);
    }
    @Test void energy(){
        var r=calc("energy",Map.of("devices",100d,"oldWatts",60d,"newWatts",10d,"hours",8d,"days",20d,"tariff",6d));
        assertEquals(800d,r.get("savedKwh"),0.001);
    }
    @Test void recycling(){
        assertEquals(2000d,calc("recycling",Map.of("people",500d,"kgPerPerson",.5,"days",20d,"recovery",40d)).get("recoveredKg"),.001);
    }
    @Test void compost(){
        assertEquals(175d,calc("compost",Map.of("dailyKg",25d,"days",20d,"yield",35d)).get("compostKg"),.001);
    }
    @Test void forest(){
        assertEquals(6375d,calc("forest",Map.of("trees",100d,"survival",85d,"kgPerTreeYear",15d,"years",5d)).get("hypotheticalCo2Kg"),.001);
    }
    @Test void carbon(){
        assertEquals(32d,calc("carbon",Map.of("dailyKm",20d,"days",20d,"factor",.2,"reduction",40d)).get("avoidedCo2e"),.001);
    }
    @Test void business(){
        var r=calc("business",Map.of("kwh",1500d,"fuelLiters",100d,"electricFactor",.4,"fuelFactor",2.31,"electricReduction",30d,"fuelReduction",35d));
        assertEquals(831d,r.get("currentCo2e"),.001);
        assertEquals(260.85,r.get("avoidedCo2e"),.001);
    }
    @Test void investment(){
        var r=calc("investment",Map.of("investment",15000d,"monthlySaving",1800d,"maintenance",200d));
        assertEquals(9.375,r.get("paybackMonths"),.001);
        assertFalse(calc("investment",Map.of("investment",15000d,"monthlySaving",100d,"maintenance",200d)).containsKey("paybackMonths"));
    }
    @Test void rejectsInvalidInputs(){
        assertThrows(IllegalArgumentException.class,()->calc("water",Map.of("area",-1d,"rain",150d,"efficiency",80d,"tariff",25d)));
        assertThrows(IllegalArgumentException.class,()->calc("water",Map.of("area",70d,"rain",150d,"efficiency",101d,"tariff",25d)));
        assertThrows(IllegalArgumentException.class,()->calc("water",Map.of("area",70d,"rain",150d,"efficiency",80d,"tariff",25d,"extra",0d)));
        assertThrows(IllegalArgumentException.class,()->calc("water",Map.of("area",70d)));
        assertThrows(IllegalArgumentException.class,()->calc("water",Map.of("area",Double.NaN,"rain",150d,"efficiency",80d,"tariff",25d)));
        assertThrows(IllegalArgumentException.class,()->calc("unknown",Map.of()));
    }
}

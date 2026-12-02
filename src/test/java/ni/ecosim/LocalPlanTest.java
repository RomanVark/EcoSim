package ni.ecosim;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocalPlanTest {
    private final SimulationEngine engine=new SimulationEngine();
    Map<String,Double> plan(String profile,double kwh,double water,double waterMonths,double fuel,double investment,double maintenance,double eTariff,double wTariff){
        return engine.calculate(new SimulationEngine.Request("plan",profile,Map.ofEntries(
            Map.entry("savedKwh",kwh),Map.entry("electricMonths",12d),
            Map.entry("savedWaterM3",water),Map.entry("waterMonths",waterMonths),
            Map.entry("savedFuelLiters",fuel),Map.entry("fuelMonths",12d),
            Map.entry("investment",investment),Map.entry("maintenance",maintenance),
            Map.entry("electricTariff",eTariff),Map.entry("waterTariff",wTariff),
            Map.entry("fuelPrice",47.82),Map.entry("electricFactor",.295),Map.entry("fuelFactor",2.35)))).outputs();
    }
    @Test void household(){
        assertEquals(6689.532,plan("INDIVIDUAL",30,2,6,6.8,1600,30,8.3895,10.60).get("netAnnual"),.001);
        assertEquals(12428.724,plan("INDIVIDUAL",50,3,6,13.6,4000,50,8.3895,10.60).get("netAnnual"),.001);
    }
    @Test void university(){
        assertEquals(57010.56,plan("INSTITUTION",800,20,12,0,90000,1000,6.5386,26).get("netAnnual"),.001);
        assertEquals(114021.12,plan("INSTITUTION",1600,40,12,0,180000,2000,6.5386,26).get("netAnnual"),.001);
    }
    @Test void company(){
        assertEquals(29916.24,plan("COMPANY",150,0,0,30,8000,250,8.7228,26).get("netAnnual"),.001);
        assertEquals(54694.08,plan("COMPANY",300,0,0,50,20000,450,8.7228,26).get("netAnnual"),.001);
    }
}

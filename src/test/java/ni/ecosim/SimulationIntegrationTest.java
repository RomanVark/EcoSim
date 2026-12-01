package ni.ecosim;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="ECOSIM_INTEGRATION",matches="true")
@Transactional
class SimulationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    static final String WATER="""
        {"model":"water","profile":"INDIVIDUAL","inputs":{"area":70,"rain":150,"efficiency":80,"tariff":25}}
        """;
    @Test void publicCalculationAndPrivateHistory() throws Exception {
        mvc.perform(post("/api/calculate").contentType("application/json").content(WATER))
            .andExpect(status().isOk()).andExpect(jsonPath("$.outputs.liters").value(8400));
        mvc.perform(get("/api/history")).andExpect(status().isUnauthorized());
        String save="{\"label\":\"Prueba privada\",\"simulation\":"+WATER+"}";
        mvc.perform(post("/api/history").with(user("test_roman")).contentType("application/json").content(save))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/history").with(user("test_roman")).with(csrf()).contentType("application/json").content(save))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/history").with(user("test_roman"))).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].label").value("Prueba privada"));
        mvc.perform(get("/api/history").with(user("test_other"))).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }
    @Test void rejectsOrphanModel() {
        assertThrows(DataIntegrityViolationException.class,()->db.update("""
            INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
            VALUES ('test','missing',1,'INDIVIDUAL','test','{"x":1}','{"x":1}')
            """));
    }
}

package ni.ecosim;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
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
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder encoder;
    @BeforeEach void users(){db.update("INSERT INTO app_user(username) VALUES (?), (?)", "test_roman","test_other");}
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
    @Test void referencesAndRegistration() throws Exception {
        mvc.perform(get("/api/references")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(12));
        String body="{\"username\":\"test_new\",\"password\":\"long-test-password\"}";
        mvc.perform(post("/api/register").contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/register").with(csrf()).contentType("application/json").content(body)).andExpect(status().isCreated());
        String hash=db.queryForObject("SELECT password_hash FROM app_user WHERE username='test_new'",String.class);
        assertTrue(encoder.matches("long-test-password",hash));
        mvc.perform(post("/login").with(csrf()).param("username","test_new").param("password","long-test-password"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/"));
        mvc.perform(post("/api/register").with(csrf()).contentType("application/json").content(body)).andExpect(status().isConflict());
    }
    @Test void organizationIsolation() throws Exception {
        String response=mvc.perform(post("/api/organizations").with(user("test_roman")).with(csrf())
            .contentType("application/json").content("{\"name\":\"Campus de prueba\",\"profile\":\"INSTITUTION\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id=json.readTree(response).get("id").asLong();
        String path="/api/history?organizationId="+id;
        String save="{\"label\":\"Compartida\",\"organizationId\":"+id+",\"simulation\":"+WATER.replace("INDIVIDUAL","INSTITUTION")+"}";
        mvc.perform(post("/api/history").with(user("test_other")).with(csrf()).contentType("application/json").content(save))
            .andExpect(status().isForbidden());
        mvc.perform(get(path).with(user("test_other"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/history").with(user("test_roman")).with(csrf()).contentType("application/json").content(save))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/history").with(user("test_roman"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(path).with(user("test_roman"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].label").value("Compartida"));
        db.update("UPDATE app_user SET password_hash=?,enabled=true WHERE username='test_other'",encoder.encode("test-password"));
        mvc.perform(post("/api/organizations/"+id+"/members").with(user("test_roman")).with(csrf())
            .contentType("application/json").content("{\"username\":\"test_other\"}")).andExpect(status().isCreated());
        mvc.perform(get(path).with(user("test_other"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].label").value("Compartida"));
    }
    @Test void rejectsOrphanModel() {
        assertThrows(DataIntegrityViolationException.class,()->db.update("""
            INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
            VALUES ('test_roman','missing',1,'INDIVIDUAL','test','{"x":1}','{"x":1}')
            """));
    }
}

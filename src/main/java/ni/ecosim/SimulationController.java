package ni.ecosim;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SimulationController {
    private final SimulationEngine engine;
    private final JdbcTemplate db;
    private final ObjectMapper json;
    public SimulationController(SimulationEngine engine,JdbcTemplate db,ObjectMapper json) {
        this.engine=engine; this.db=db; this.json=json;
    }
    @PostMapping("/calculate")
    public SimulationEngine.Result calculate(@RequestBody SimulationEngine.Request request) {
        return engine.calculate(request);
    }
    public record SaveRequest(String label, SimulationEngine.Request simulation) {}
    @PostMapping("/history")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> save(@RequestBody SaveRequest body,Principal principal) {
        if(body.label()==null || body.label().isBlank() || body.label().strip().length()>120)
            throw new IllegalArgumentException("El nombre debe tener de 1 a 120 caracteres.");
        var r=engine.calculate(body.simulation());
        Long id=db.queryForObject("""
            INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs)
            VALUES (?,?,?,?,?,CAST(? AS jsonb),CAST(? AS jsonb)) RETURNING id
            """,Long.class,principal.getName(),r.model(),r.version(),r.profile(),body.label().strip(),encode(r.inputs()),encode(r.outputs()));
        return Map.of("id",id,"result",r);
    }
    @GetMapping("/history")
    public List<Map<String,Object>> history(Principal principal) {
        return db.query("""
            SELECT id,model_code,model_version,profile,label,inputs::text,outputs::text,created_at
            FROM simulation WHERE owner_username=? ORDER BY created_at DESC,id DESC LIMIT 100
            """,(rs,row)->{
                Map<String,Object> m=new LinkedHashMap<>();
                m.put("id",rs.getLong("id"));m.put("model",rs.getString("model_code"));
                m.put("version",rs.getInt("model_version"));m.put("profile",rs.getString("profile"));
                m.put("label",rs.getString("label"));m.put("inputs",decode(rs.getString(6)));
                m.put("outputs",decode(rs.getString(7)));m.put("createdAt",rs.getTimestamp("created_at").toInstant());
                return m;
            },principal.getName());
    }
    @GetMapping("/csrf")
    public Map<String,String> csrf(CsrfToken token) {
        return Map.of("headerName",token.getHeaderName(),"token",token.getToken());
    }
    private String encode(Object value) {
        try{return json.writeValueAsString(value);}catch(JsonProcessingException e){throw new IllegalStateException(e);}
    }
    private JsonNode decode(String value) {
        try{return json.readTree(value);}catch(JsonProcessingException e){throw new IllegalStateException(e);}
    }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> badInput(IllegalArgumentException e){return Map.of("error",e.getMessage());}
}

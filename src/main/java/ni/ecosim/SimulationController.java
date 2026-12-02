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
    private final OrganizationController organizations;
    public SimulationController(SimulationEngine engine,JdbcTemplate db,ObjectMapper json,OrganizationController organizations) {
        this.engine=engine; this.db=db; this.json=json; this.organizations=organizations;
    }
    @PostMapping("/calculate")
    public SimulationEngine.Result calculate(@RequestBody SimulationEngine.Request request) {
        return engine.calculate(request);
    }
    public record SaveRequest(String label, SimulationEngine.Request simulation, Long organizationId) {}
    @PostMapping("/history")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Object> save(@RequestBody SaveRequest body,Principal principal) {
        if(body.label()==null || body.label().isBlank() || body.label().strip().length()>120)
            throw new IllegalArgumentException("El nombre debe tener de 1 a 120 caracteres.");
        var r=engine.calculate(body.simulation());
        if(body.organizationId()!=null && !organizations.requireMembership(body.organizationId(),principal.getName()).profile().equals(r.profile()))
            throw new IllegalArgumentException("El perfil no coincide con la organización.");
        Long id=db.queryForObject("""
            INSERT INTO simulation(owner_username,model_code,model_version,profile,label,inputs,outputs,organization_id)
            VALUES (?,?,?,?,?,CAST(? AS jsonb),CAST(? AS jsonb),?) RETURNING id
            """,Long.class,principal.getName(),r.model(),r.version(),r.profile(),body.label().strip(),encode(r.inputs()),encode(r.outputs()),body.organizationId());
        return Map.of("id",id,"result",r);
    }
    @GetMapping("/history")
    public List<Map<String,Object>> history(Principal principal,@RequestParam(required=false) Long organizationId) {
        if(organizationId!=null)organizations.requireMembership(organizationId,principal.getName());
        String filter=organizationId==null?"owner_username=? AND organization_id IS NULL":"organization_id=?";
        Object key=organizationId==null?principal.getName():organizationId;
        return db.query("""
            SELECT id,model_code,model_version,profile,label,inputs::text,outputs::text,created_at
            FROM simulation WHERE %s ORDER BY created_at DESC,id DESC LIMIT 100
            """.formatted(filter),(rs,row)->{
                Map<String,Object> m=new LinkedHashMap<>();
                m.put("id",rs.getLong("id"));m.put("model",rs.getString("model_code"));
                m.put("version",rs.getInt("model_version"));m.put("profile",rs.getString("profile"));
                m.put("label",rs.getString("label"));m.put("inputs",decode(rs.getString(6)));
                m.put("outputs",decode(rs.getString(7)));m.put("createdAt",rs.getTimestamp("created_at").toInstant());
                return m;
            },key);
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

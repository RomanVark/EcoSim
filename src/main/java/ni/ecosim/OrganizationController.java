package ni.ecosim;

import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {
    private final JdbcTemplate db;
    public OrganizationController(JdbcTemplate db){this.db=db;}
    public record Create(String name,String profile){}
    public record Member(String username){}
    public record Organization(long id,String name,String profile,String role){}
    @GetMapping
    public List<Organization> list(Principal principal){
        return db.query("""
            SELECT o.id,o.name,o.profile,m.role FROM organization o JOIN organization_member m ON m.organization_id=o.id
            WHERE m.username=? ORDER BY o.name,o.id
            """,(rs,i)->new Organization(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4)),principal.getName());
    }
    @PostMapping
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    public Organization create(@RequestBody Create body,Principal principal){
        if(body.name()==null||body.name().isBlank()||body.name().strip().length()>160||
           !("COMPANY".equals(body.profile())||"INSTITUTION".equals(body.profile())))
            throw new IllegalArgumentException("Nombre y perfil institucional o empresarial requeridos.");
        long id=db.queryForObject("INSERT INTO organization(name,profile) VALUES (?,?) RETURNING id",Long.class,body.name().strip(),body.profile());
        db.update("INSERT INTO organization_member(organization_id,username,role) VALUES (?,?,'OWNER')",id,principal.getName());
        return new Organization(id,body.name().strip(),body.profile(),"OWNER");
    }
    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Map<String,String> addMember(@PathVariable long id,@RequestBody Member body,Principal principal){
        if(!"OWNER".equals(requireMembership(id,principal.getName()).role()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(body.username()==null||body.username().isBlank())throw new IllegalArgumentException("Usuario requerido.");
        int n=db.update("""
            INSERT INTO organization_member(organization_id,username,role)
            SELECT ?,username,'MEMBER' FROM app_user WHERE username=? AND enabled
            ON CONFLICT DO NOTHING
            """,id,body.username().strip());
        if(n==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Usuario no disponible o ya pertenece");
        return Map.of("username",body.username().strip(),"role","MEMBER");
    }
    Organization requireMembership(long id,String username){
        return db.query("""
            SELECT o.id,o.name,o.profile,m.role FROM organization o JOIN organization_member m ON m.organization_id=o.id
            WHERE o.id=? AND m.username=?
            """,(rs,i)->new Organization(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getString(4)),id,username)
            .stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String,String> invalid(IllegalArgumentException e){return Map.of("error",e.getMessage());}
}

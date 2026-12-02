package ni.ecosim;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/references")
public class ReferenceController {
    private final JdbcTemplate db;
    public ReferenceController(JdbcTemplate db){this.db=db;}
    public record Reference(String code,int version,String label,double value,String unit,String source,String period,String limitation){}
    @GetMapping
    public List<Reference> list(){
        return db.query("""
            SELECT DISTINCT ON (code) code,version,label,value,unit,source,period,limitation
            FROM reference_parameter ORDER BY code,version DESC
            """,(rs,i)->new Reference(rs.getString(1),rs.getInt(2),rs.getString(3),rs.getDouble(4),rs.getString(5),rs.getString(6),rs.getString(7),rs.getString(8)));
    }
}

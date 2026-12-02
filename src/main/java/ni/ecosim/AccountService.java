package ni.ecosim;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService implements UserDetailsService {
    private static final Pattern USERNAME=Pattern.compile("[a-z0-9][a-z0-9_.-]{2,39}");
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final String bootstrapUser;
    private final String bootstrapPassword;
    public AccountService(JdbcTemplate db,PasswordEncoder encoder,
            @Value("${ECOSIM_USER:roman}") String bootstrapUser,
            @Value("${ECOSIM_PASSWORD:}") String bootstrapPassword){
        this.db=db;this.encoder=encoder;this.bootstrapUser=bootstrapUser;this.bootstrapPassword=bootstrapPassword;
    }
    @Override public UserDetails loadUserByUsername(String username){
        return db.query("SELECT username,password_hash,enabled,role FROM app_user WHERE username=?",
            (rs,i)->User.withUsername(rs.getString(1))
                .password(rs.getString(2)==null?"":rs.getString(2))
                .disabled(!rs.getBoolean(3)).roles(rs.getString(4)).build(),username)
            .stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Usuario no encontrado"));
    }
    public String register(String raw,String password){
        String name=raw==null?"":raw.strip().toLowerCase(Locale.ROOT);
        if(!USERNAME.matcher(name).matches())throw new IllegalArgumentException("Usuario: 3 a 40 caracteres (letras, números, punto, guion).");
        validatePassword(password);
        if(!bootstrapPassword.isEmpty() && name.equalsIgnoreCase(bootstrapUser))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Usuario reservado");
        int inserted=db.update("INSERT INTO app_user(username,password_hash,enabled) VALUES (?,?,true) ON CONFLICT DO NOTHING",name,encoder.encode(password));
        if(inserted==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Usuario no disponible");
        return name;
    }
    private static void validatePassword(String password){
        if(password==null||password.length()<10||password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Contraseña: mínimo 10 caracteres y máximo 72 bytes UTF-8.");
    }
    // No cambia contraseñas de cuentas existentes. Solo provisiona una cuenta nueva
    // o recupera la cuenta histórica explícitamente indicada por el operador.
    public void bootstrap(){
        if(bootstrapPassword.isEmpty())return;
        validatePassword(bootstrapPassword);
        if(bootstrapUser.isBlank()||bootstrapUser.length()>100||!bootstrapUser.equals(bootstrapUser.strip()))
            throw new IllegalArgumentException("ECOSIM_USER inválido");
        db.update("""
            INSERT INTO app_user(username,password_hash,enabled,role) VALUES (?,?,true,'ADMIN')
            ON CONFLICT(username) DO UPDATE SET password_hash=EXCLUDED.password_hash,enabled=true,role='ADMIN'
            WHERE app_user.password_hash IS NULL
            """,bootstrapUser,encoder.encode(bootstrapPassword));
    }
}
@Configuration
class AccountBeans {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
    @Bean ApplicationRunner bootstrapAccount(AccountService accounts){return args->accounts.bootstrap();}
}

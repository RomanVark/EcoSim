package ni.ecosim;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
public class SecurityConfig {
    @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST,"/api/calculate").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/references","/api/csrf").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/register").permitAll()
                .requestMatchers(HttpMethod.GET,"/","/index.html","/app.js","/styles.css","/manifest.webmanifest","/sw.js","/icon.svg","/login","/error").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().denyAll())
            .csrf(csrf -> csrf.ignoringRequestMatchers(new AntPathRequestMatcher("/api/calculate","POST")))
            .formLogin(form -> form.defaultSuccessUrl("/",true).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/"))
            .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),new AntPathRequestMatcher("/api/**")))
            .build();
    }
}

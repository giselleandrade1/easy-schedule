package br.edu.ads.easyschedule.config;
import br.edu.ads.easyschedule.repository.UsuarioRepository;
import br.edu.ads.easyschedule.model.Usuario;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import java.time.*;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
 @Bean Clock clock(@Value("${app.zone}") String zone) { return Clock.system(ZoneId.of(zone)); }
 @Bean UserDetailsService users(UsuarioRepository repo) {
  return email -> { Usuario u=repo.findByEmailIgnoreCase(email).orElseThrow(()->new UsernameNotFoundException("Credenciais inválidas"));
   return User.withUsername(u.getEmail()).password(u.getSenha()).roles(u.getPapel()).build(); };
 }
 @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
  return http.authorizeHttpRequests(a->a.requestMatchers("/login","/css/**","/error").permitAll().anyRequest().hasRole("ADMIN"))
   .formLogin(f->f.loginPage("/login").defaultSuccessUrl("/",true).permitAll())
   .logout(l->l.logoutSuccessUrl("/login?logout")).build();
 }
 @Bean @Profile("!test") CommandLineRunner seedAdmin(UsuarioRepository repo,PasswordEncoder encoder,@Value("${ADMIN_PASSWORD}") String adminPassword) {
  return args -> { if(!repo.existsByEmailIgnoreCase("admin@easyschedule.app")) { Usuario u=new Usuario(); u.setEmail("admin@easyschedule.app"); u.setSenha(encoder.encode(adminPassword)); u.setPapel("ADMIN"); repo.save(u); } };
 }
}

package br.edu.ads.easyschedule.config;
import br.edu.ads.easyschedule.repository.UsuarioRepository;
import br.edu.ads.easyschedule.repository.ClienteRepository;
import br.edu.ads.easyschedule.model.Usuario;
import br.edu.ads.easyschedule.model.Cliente;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import java.time.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
 @Bean Clock clock(@Value("${app.zone}") String zone) { return Clock.system(ZoneId.of(zone)); }
 @Bean UserDetailsService users(UsuarioRepository repo) {
  return email -> { Usuario u=repo.findByEmailIgnoreCase(email).orElseThrow(()->new UsernameNotFoundException("Credenciais inválidas"));
   String papel=u.getPapel()==null?"":u.getPapel().trim().toUpperCase(java.util.Locale.ROOT);
   if(papel.startsWith("ROLE_")) papel=papel.substring("ROLE_".length());
   return User.withUsername(u.getEmail()).password(u.getSenha()).roles(papel).build(); };
 }
 @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
  AccessDeniedHandler accessDenied=(request,response,exception)->response.sendRedirect("/acesso-negado");
  return http.csrf(Customizer.withDefaults())
   .authorizeHttpRequests(a->a.requestMatchers("/login","/health","/css/**","/error","/acesso-negado").permitAll().requestMatchers("/cliente","/cliente/**").hasRole("CLIENT").anyRequest().hasRole("ADMIN"))
   .formLogin(f->f.loginPage("/login").successHandler((request,response,authentication)->{
    boolean cliente=authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_CLIENT"));
    response.sendRedirect(cliente?"/cliente":"/");
   }).permitAll())
   .logout(l->l.logoutSuccessUrl("/login?logout"))
   .exceptionHandling(e->e.accessDeniedHandler(accessDenied)).build();
 }
 @Bean @Profile("!test") CommandLineRunner seedClient(UsuarioRepository usuarios,ClienteRepository clientes,PasswordEncoder encoder,@Value("${CLIENT_EMAIL:client@easyschedule.app}") String clientEmail,@Value("${CLIENT_PASSWORD:@Client123!}") String clientPassword) {
  return args -> {
   String email=clientEmail.trim().toLowerCase(java.util.Locale.ROOT);
   Usuario u=usuarios.findByEmailIgnoreCase(email).orElse(null);
   if(u==null){u=new Usuario();u.setEmail(email);u.setSenha(encoder.encode(clientPassword));u.setPapel("CLIENT");usuarios.save(u);}
   else if(!"CLIENT".equalsIgnoreCase(u.getPapel()) || !encoder.matches(clientPassword,u.getSenha())){u.setPapel("CLIENT");u.setSenha(encoder.encode(clientPassword));usuarios.save(u);}
   if(!clientes.existsByEmailIgnoreCase(email)){Cliente c=new Cliente();c.setEmail(email);c.setNome("Cliente EasySchedule");clientes.save(c);}
  };
 }
 @Bean @Profile("!test") CommandLineRunner seedAdmin(UsuarioRepository repo,PasswordEncoder encoder,@Value("${ADMIN_EMAIL:admin@easyschedule.app}") String adminEmail,@Value("${ADMIN_PASSWORD:@Admin123!}") String adminPassword) {
  return args -> {
   Logger log=LoggerFactory.getLogger(SecurityConfig.class);
   boolean informada=adminPassword!=null && !adminPassword.isBlank();
   Usuario u=repo.findByEmailIgnoreCase(adminEmail).orElse(null);
   if(u==null) {
    String senha=informada?adminPassword:gerarSenha();
    u=new Usuario(); u.setEmail(adminEmail.trim().toLowerCase(java.util.Locale.ROOT)); u.setSenha(encoder.encode(senha)); u.setPapel("ADMIN"); repo.save(u);
    if(informada) log.info("Usuário administrador {} criado com a senha definida em ADMIN_PASSWORD.",adminEmail);
    else log.warn("ADMIN_PASSWORD não definida. Senha gerada para {}: {} (defina ADMIN_PASSWORD no provedor de deploy para escolher a sua).",adminEmail,senha);
   } else if(informada && !encoder.matches(adminPassword,u.getSenha())) {
    // ADMIN_PASSWORD é a fonte da verdade: se mudar no provedor, a senha do admin é atualizada no próximo deploy.
    u.setSenha(encoder.encode(adminPassword)); repo.save(u);
    log.info("Senha do administrador {} atualizada a partir de ADMIN_PASSWORD.",adminEmail);
   }
  };
 }
 private static String gerarSenha() {
  String chars="ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
  java.security.SecureRandom r=new java.security.SecureRandom(); StringBuilder b=new StringBuilder();
  for(int i=0;i<16;i++) b.append(chars.charAt(r.nextInt(chars.length())));
  return b.toString();
 }
}

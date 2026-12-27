package br.edu.ads.easyschedule.config;

import br.edu.ads.easyschedule.model.Cliente;
import br.edu.ads.easyschedule.model.Usuario;
import br.edu.ads.easyschedule.repository.ClienteRepository;
import br.edu.ads.easyschedule.repository.UsuarioRepository;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    Clock clock(@Value("${app.zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

    @Bean
    UserDetailsService users(UsuarioRepository repo) {
        return email -> {
            Usuario usuario = repo.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));
            String papel = usuario.getPapel() == null
                    ? ""
                    : usuario.getPapel().trim().toUpperCase(Locale.ROOT);
            if (papel.startsWith("ROLE_")) {
                papel = papel.substring("ROLE_".length());
            }
            return User.withUsername(usuario.getEmail())
                    .password(usuario.getSenha())
                    .roles(papel)
                    .build();
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        requestCache.setMatchingRequestParameterName(null);
        AccessDeniedHandler accessDenied = (request, response, exception) -> {
            if (exception instanceof CsrfException) {
                response.sendError(403);
            } else {
                response.sendRedirect(request.getContextPath() + "/acesso-negado");
            }
        };

        return http
                .csrf(Customizer.withDefaults())
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'; object-src 'none'"))
                        .frameOptions(frame -> frame.deny())
                        .addHeaderWriter(new StaticHeadersWriter(
                                "Permissions-Policy", "camera=(), microphone=(), geolocation=()")))
                .requestCache(cache -> cache.requestCache(requestCache))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/", "/login", "/servicos-publicos", "/health", "/actuator/health",
                                "/css/**", "/js/**", "/images/**", "/favicon.ico", "/error", "/acesso-negado")
                        .permitAll()
                        .requestMatchers("/painel").authenticated()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/cliente", "/cliente/**").hasRole("CLIENT")
                        .requestMatchers("/profissional", "/profissional/**").hasRole("PROFESSIONAL")
                        .anyRequest().hasRole("ADMIN"))
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler((request, response, authentication) ->
                                redirecionarAposLogin(request, response, authentication, requestCache))
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .exceptionHandling(exceptions -> exceptions.accessDeniedHandler(accessDenied))
                .build();
    }

    private void redirecionarAposLogin(
            jakarta.servlet.http.HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response,
            Authentication authentication,
            HttpSessionRequestCache requestCache) throws java.io.IOException {
        String destino = painel(authentication);
        SavedRequest savedRequest = requestCache.getRequest(request, response);
        if (savedRequest != null) {
            requestCache.removeRequest(request, response);
            URI urlSalva = URI.create(savedRequest.getRedirectUrl());
            String caminho = normalizarCaminho(request.getContextPath(), urlSalva.getRawPath());
            if (podeAcessar(authentication, caminho)) {
                destino = caminho;
                String query = urlSalva.getRawQuery();
                if (query != null && !query.contains("\r") && !query.contains("\n")) {
                    destino += "?" + query;
                }
            }
        }
        response.sendRedirect(response.encodeRedirectURL(request.getContextPath() + destino));
    }

    private String painel(Authentication authentication) {
        if (temPapel(authentication, "ROLE_CLIENT")) {
            return "/cliente";
        }
        if (temPapel(authentication, "ROLE_PROFESSIONAL")) {
            return "/profissional";
        }
        return temPapel(authentication, "ROLE_ADMIN") ? "/admin" : "/acesso-negado";
    }

    private boolean podeAcessar(Authentication authentication, String caminho) {
        if (caminho == null || caminho.isBlank()) {
            return false;
        }
        if (temPapel(authentication, "ROLE_CLIENT")) {
            return pertenceA(caminho, "/cliente");
        }
        if (temPapel(authentication, "ROLE_PROFESSIONAL")) {
            return pertenceA(caminho, "/profissional");
        }
        if (temPapel(authentication, "ROLE_ADMIN")) {
            return !pertenceA(caminho, "/cliente") && !pertenceA(caminho, "/profissional");
        }
        return false;
    }

    private boolean temPapel(Authentication authentication, String papel) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> papel.equals(authority.getAuthority()));
    }

    private boolean pertenceA(String caminho, String area) {
        return caminho.equals(area) || caminho.startsWith(area + "/");
    }

    private String normalizarCaminho(String contexto, String requestUri) {
        if (requestUri == null || requestUri.contains("\r") || requestUri.contains("\n")) {
            return null;
        }
        if (contexto != null && !contexto.isEmpty()) {
            if (requestUri.equals(contexto)) {
                return "/";
            }
            if (requestUri.startsWith(contexto + "/")) {
                return requestUri.substring(contexto.length());
            }
        }
        return requestUri.startsWith("/") ? requestUri : null;
    }

    @Bean
    @Profile("!test")
    CommandLineRunner seedClient(
            UsuarioRepository usuarios,
            ClienteRepository clientes,
            PasswordEncoder encoder,
            @Value("${CLIENT_EMAIL:}") String clientEmail,
            @Value("${CLIENT_PASSWORD:}") String clientPassword) {
        return args -> {
            if (clientEmail.isBlank() && clientPassword.isBlank()) {
                return;
            }
            if (clientEmail.isBlank() || clientPassword.isBlank()) {
                throw new IllegalStateException(
                        "Configure CLIENT_EMAIL e CLIENT_PASSWORD juntos para criar a conta de cliente.");
            }
            validarSenhaInicial("CLIENT_PASSWORD", clientPassword);
            String email = clientEmail.trim().toLowerCase(Locale.ROOT);
            Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
            if (usuario == null) {
                usuario = new Usuario();
                usuario.setEmail(email);
                usuario.setSenha(encoder.encode(clientPassword));
                usuario.setPapel("CLIENT");
                usuarios.save(usuario);
            } else if (!"CLIENT".equalsIgnoreCase(usuario.getPapel())) {
                throw new IllegalStateException(
                        "CLIENT_EMAIL já está associado a um usuário com outro papel.");
            }
            if (!clientes.existsByEmailIgnoreCase(email)) {
                Cliente cliente = new Cliente();
                cliente.setEmail(email);
                cliente.setNome("Cliente EasySchedule");
                clientes.save(cliente);
            }
        };
    }

    @Bean
    @Profile("!test")
    CommandLineRunner seedAdmin(
            UsuarioRepository repo,
            PasswordEncoder encoder,
            @Value("${ADMIN_EMAIL:admin@easyschedule.app}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return args -> {
            validarSenhaInicial("ADMIN_PASSWORD", adminPassword);
            Usuario usuario = repo.findByEmailIgnoreCase(adminEmail).orElse(null);
            if (usuario == null) {
                usuario = new Usuario();
                usuario.setEmail(adminEmail.trim().toLowerCase(Locale.ROOT));
                usuario.setSenha(encoder.encode(adminPassword));
                usuario.setPapel("ADMIN");
                repo.save(usuario);
            } else if (!"ADMIN".equalsIgnoreCase(usuario.getPapel())) {
                throw new IllegalStateException(
                        "ADMIN_EMAIL já está associado a um usuário com outro papel.");
            } else if (!encoder.matches(adminPassword, usuario.getSenha())) {
                usuario.setSenha(encoder.encode(adminPassword));
                repo.save(usuario);
            }
        };
    }

    static void validarSenhaInicial(String propriedade, String senha) {
        int tamanho = senha == null ? 0 : senha.getBytes(StandardCharsets.UTF_8).length;
        if (tamanho < 12 || tamanho > 72) {
            throw new IllegalStateException(propriedade + " deve conter entre 12 e 72 bytes em UTF-8.");
        }
    }
}

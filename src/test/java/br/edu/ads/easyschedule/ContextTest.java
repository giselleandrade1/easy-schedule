package br.edu.ads.easyschedule;
import br.edu.ads.easyschedule.model.Usuario;
import br.edu.ads.easyschedule.repository.UsuarioRepository;
import br.edu.ads.easyschedule.repository.ClienteRepository;
import br.edu.ads.easyschedule.model.Cliente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ContextTest {
 @Autowired MockMvc mockMvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired ClienteRepository clientes;
 @Autowired PasswordEncoder encoder;

 @BeforeEach
 void configurarUsuarioAdmin() {
  usuarios.findByEmailIgnoreCase("admin@easyschedule.app").ifPresent(usuarios::delete);
  Usuario admin = new Usuario();
  admin.setEmail("admin@easyschedule.app");
  admin.setSenha(encoder.encode("@Admin123!"));
  admin.setPapel("ADMIN");
  usuarios.save(admin);
 }

 @Test void contextoComFlywayEH2() {}

 @Test void loginDoAdministradorFunciona() throws Exception {
  mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","@Admin123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/"));
 }

 @Test void administradorComPapelPrefixadoAcessaAplicacao() throws Exception {
  Usuario admin = usuarios.findByEmailIgnoreCase("admin@easyschedule.app").orElseThrow();
  admin.setPapel("ROLE_ADMIN");
  usuarios.save(admin);

  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","@Admin123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/"))
   .andReturn();

  mockMvc.perform(get("/").session((MockHttpSession) login.getRequest().getSession(false)))
   .andExpect(status().isOk());
 }

 @Test void paginasProtegidasRenderizamComCsrf() throws Exception {
  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","@Admin123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();
  MockHttpSession sessao=(MockHttpSession) login.getRequest().getSession(false);
  for(String pagina : new String[]{"/","/agenda","/agendamentos","/clientes","/profissionais","/servicos","/financeiro","/relatorios","/configuracoes"}) {
   mockMvc.perform(get(pagina).session(sessao)).andExpect(status().isOk());
  }
 }

 @Test void paginaInexistenteNaoExibeWhitelabel() throws Exception {
  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","@Admin123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();

  mockMvc.perform(get("/pagina-inexistente")
    .session((MockHttpSession) login.getRequest().getSession(false)))
   .andExpect(status().isNotFound());
 }

 @Test void healthCheckRespondeSemAutenticacao() throws Exception {
  mockMvc.perform(get("/health")).andExpect(status().isOk()).andExpect(content().string(""));
 }

 @Test void clienteAcessaSomenteSuaArea() throws Exception {
  clientes.findByEmailIgnoreCase("client@easyschedule.app").ifPresent(clientes::delete);
  Cliente cliente=new Cliente();cliente.setNome("Cliente de teste");cliente.setEmail("client@easyschedule.app");clientes.save(cliente);
  Usuario usuario=new Usuario();usuario.setEmail("client@easyschedule.app");usuario.setSenha(encoder.encode("@Client123!"));usuario.setPapel("CLIENT");usuarios.save(usuario);

  var login=mockMvc.perform(post("/login")
    .param("username","client@easyschedule.app")
    .param("password","@Client123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/cliente"))
   .andReturn();
  MockHttpSession sessao=(MockHttpSession) login.getRequest().getSession(false);

  mockMvc.perform(get("/cliente").session(sessao)).andExpect(status().isOk());
  mockMvc.perform(get("/").session(sessao)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/acesso-negado"));
 }
}

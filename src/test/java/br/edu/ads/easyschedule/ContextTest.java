package br.edu.ads.easyschedule;
import br.edu.ads.easyschedule.model.Usuario;
import br.edu.ads.easyschedule.repository.UsuarioRepository;
import br.edu.ads.easyschedule.repository.ClienteRepository;
import br.edu.ads.easyschedule.repository.ProfissionalRepository;
import br.edu.ads.easyschedule.service.AgendamentoService;
import br.edu.ads.easyschedule.service.FinanceiroService;
import br.edu.ads.easyschedule.model.Cliente;
import br.edu.ads.easyschedule.model.Profissional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ContextTest {
 @Autowired MockMvc mockMvc;
 @Autowired UsuarioRepository usuarios;
 @Autowired ClienteRepository clientes;
 @Autowired ProfissionalRepository profissionais;
 @Autowired PasswordEncoder encoder;
 @Autowired AgendamentoService agenda;
 @Autowired FinanceiroService financeiro;

 @BeforeEach
 void configurarUsuarioAdmin() {
  usuarios.findByEmailIgnoreCase("admin@easyschedule.app").ifPresent(usuarios::delete);
  Usuario admin = new Usuario();
  admin.setEmail("admin@easyschedule.app");
  admin.setSenha(encoder.encode("TestAdminPassword123!"));
  admin.setPapel("ADMIN");
  usuarios.save(admin);
 }

 @Test void contextoComFlywayEH2() {}

 @Test void loginDoAdministradorFunciona() throws Exception {
  mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/admin"));
 }

 @Test void paginaPublicaEcatalogoSaoAcessiveisSemLogin() throws Exception {
  mockMvc.perform(get("/"))
   .andExpect(status().isOk())
   .andExpect(content().string(containsString("Sua rotina de atendimentos")))
   .andExpect(content().string(containsString("Corte de cabelo")))
   .andExpect(content().string(containsString("R$ 60,00")))
   .andExpect(content().string(containsString("fale com a equipe responsável")));
  mockMvc.perform(get("/servicos-publicos"))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/#servicos"));
  mockMvc.perform(get("/login"))
   .andExpect(status().isOk())
   .andExpect(content().string(containsString("Entre no seu espaço.")));
 }

 @Test void visitanteEEncaminhadoAoLoginAoAcessarAreaPrivada() throws Exception {
  mockMvc.perform(get("/admin"))
   .andExpect(status().is3xxRedirection())
   .andExpect(header().string("Location",containsString("/login")));
 }

 @Test void loginRetornaAoDestinoPrivadoSolicitadoQuandoPapelPermite() throws Exception {
  var paginaPrivada = mockMvc.perform(get("/financeiro"))
   .andExpect(status().is3xxRedirection())
   .andExpect(header().string("Location",containsString("/login")))
   .andReturn();
  MockHttpSession sessao = (MockHttpSession) paginaPrivada.getRequest().getSession(false);

  mockMvc.perform(post("/login")
    .session(sessao)
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/financeiro"));
 }

 @Test void administradorComPapelPrefixadoAcessaAplicacao() throws Exception {
  Usuario admin = usuarios.findByEmailIgnoreCase("admin@easyschedule.app").orElseThrow();
  admin.setPapel("ROLE_ADMIN");
  usuarios.save(admin);

  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
    .andExpect(redirectedUrl("/admin"))
   .andReturn();

  mockMvc.perform(get("/admin").session((MockHttpSession) login.getRequest().getSession(false)))
   .andExpect(status().isOk());
 }

 @Test void paginasProtegidasRenderizamComCsrf() throws Exception {
  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();
  MockHttpSession sessao=(MockHttpSession) login.getRequest().getSession(false);
  for(String pagina : new String[]{"/admin","/agenda","/agendamentos","/clientes","/profissionais","/servicos","/financeiro","/relatorios","/configuracoes"}) {
   mockMvc.perform(get(pagina).session(sessao)).andExpect(status().isOk());
  }
  mockMvc.perform(get("/admin").session(sessao))
   .andExpect(content().string(containsString("Financeiro")));
 }

 @Test void paginaInexistenteNaoExibeWhitelabel() throws Exception {
  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();

  mockMvc.perform(get("/pagina-inexistente")
    .session((MockHttpSession) login.getRequest().getSession(false)))
   .andExpect(status().isNotFound());
 }

 @Test void healthCheckRespondeSemAutenticacao() throws Exception {
  mockMvc.perform(get("/health")).andExpect(status().isOk()).andExpect(content().string(""))
   .andExpect(header().string("Content-Security-Policy",containsString("frame-ancestors 'none'")));
  mockMvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(content().string("{\"status\":\"UP\"}"));
 }

 @Test void alteracaoDeDadosExigeCsrf() throws Exception {
  var login=mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();
  mockMvc.perform(post("/clientes")
    .session((MockHttpSession) login.getRequest().getSession(false))
    .param("nome","Sem CSRF")
    .param("email","sem-csrf@example.com"))
   .andExpect(status().isForbidden());
 }

 @Test void cadastroRejeitaEmailDeClienteDuplicado() throws Exception {
  Cliente existente=new Cliente();
  existente.setNome("Cliente existente");
  existente.setEmail("duplicado@example.com");
  clientes.save(existente);
  var login=mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();
  mockMvc.perform(post("/clientes")
    .session((MockHttpSession) login.getRequest().getSession(false))
    .with(csrf())
    .param("nome","Outro cliente")
    .param("email","DUPLICADO@example.com"))
   .andExpect(status().isBadRequest());
 }

 @Test void clienteAcessaSomenteSuaArea() throws Exception {
  clientes.findByEmailIgnoreCase("client@easyschedule.app").ifPresent(clientes::delete);
  Cliente cliente=new Cliente();cliente.setNome("Cliente de teste");cliente.setEmail("client@easyschedule.app");clientes.save(cliente);
  Usuario usuario=new Usuario();usuario.setEmail("client@easyschedule.app");usuario.setSenha(encoder.encode("TestClientPassword123!"));usuario.setPapel("CLIENT");usuarios.save(usuario);

  var login=mockMvc.perform(post("/login")
    .param("username","client@easyschedule.app")
    .param("password","TestClientPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/cliente"))
   .andReturn();
  MockHttpSession sessao=(MockHttpSession) login.getRequest().getSession(false);

  mockMvc.perform(get("/cliente").session(sessao))
   .andExpect(status().isOk())
   .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Financeiro"))));
  mockMvc.perform(get("/admin").session(sessao)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/acesso-negado"));
 }

 @Test void profissionalAcessaSomenteSuaAgenda() throws Exception {
  Profissional profissional=new Profissional();
  profissional.setNome("Profissional de teste");
  profissional.setEmail("profissional@example.com");
  profissional.setEspecialidade("Teste");
  profissionais.save(profissional);
  Usuario usuario=new Usuario();
  usuario.setEmail("profissional@example.com");
  usuario.setSenha(encoder.encode("SenhaForte123!"));
  usuario.setPapel("PROFESSIONAL");
  usuarios.save(usuario);

  var login=mockMvc.perform(post("/login")
    .param("username","profissional@example.com")
    .param("password","SenhaForte123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/profissional"))
   .andReturn();
  MockHttpSession sessao=(MockHttpSession) login.getRequest().getSession(false);

  mockMvc.perform(get("/profissional").session(sessao))
   .andExpect(status().isOk())
   .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Financeiro"))));
  mockMvc.perform(get("/clientes").session(sessao)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/acesso-negado"));
 }

 @Test void clienteNaoHerdaDestinoAdministrativoAoFazerLogin() throws Exception {
  Cliente cliente = new Cliente();
  cliente.setNome("Cliente com acesso próprio");
  cliente.setEmail("cliente-destino@example.com");
  clientes.save(cliente);
  Usuario usuario = new Usuario();
  usuario.setEmail(cliente.getEmail());
  usuario.setSenha(encoder.encode("ClienteSenhaSegura123!"));
  usuario.setPapel("CLIENT");
  usuarios.save(usuario);

  var pedidoAdmin = mockMvc.perform(get("/clientes"))
   .andExpect(status().is3xxRedirection())
   .andReturn();
  MockHttpSession sessao = (MockHttpSession) pedidoAdmin.getRequest().getSession(false);

  mockMvc.perform(post("/login")
    .session(sessao)
    .param("username",cliente.getEmail())
    .param("password","ClienteSenhaSegura123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/cliente"));
 }

 @Test void logoutEncerraSessaoEVoltaABloquearPainel() throws Exception {
  var login = mockMvc.perform(post("/login")
    .param("username","admin@easyschedule.app")
    .param("password","TestAdminPassword123!")
    .with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andReturn();
  MockHttpSession sessao = (MockHttpSession) login.getRequest().getSession(false);

  mockMvc.perform(post("/logout").session(sessao).with(csrf()))
   .andExpect(status().is3xxRedirection())
   .andExpect(redirectedUrl("/login?logout"));
  mockMvc.perform(get("/admin"))
   .andExpect(status().is3xxRedirection())
   .andExpect(header().string("Location",containsString("/login")));
 }

 @Test
 @WithMockUser(username="client@easyschedule.app",roles="CLIENT")
 void clienteNaoPodeConsultarAgendamentosComEmailDeOutraConta() {
  org.junit.jupiter.api.Assertions.assertThrows(AccessDeniedException.class,
   ()->agenda.listarDoCliente("outra-conta@example.com"));
 }

 @Test
 @WithMockUser(username="client@easyschedule.app",roles="CLIENT")
 void clienteNaoPodeAcessarResumoFinanceiroNoServico() {
  org.junit.jupiter.api.Assertions.assertThrows(AccessDeniedException.class,
   ()->financeiro.resumir(java.util.List.of()));
 }
}

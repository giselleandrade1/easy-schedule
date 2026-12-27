package br.edu.ads.easyschedule.service;
import br.edu.ads.easyschedule.dto.CadastroDtos.*;
import br.edu.ads.easyschedule.model.*;
import br.edu.ads.easyschedule.repository.*;
import br.edu.ads.easyschedule.exception.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Service
@Transactional(readOnly=true)
public class CadastroService {
 private static final Logger log=LoggerFactory.getLogger(CadastroService.class);
 private final ClienteRepository clientes; private final ProfissionalRepository profissionais; private final ServicoRepository servicos; private final ConfiguracaoRepository configs; private final UsuarioRepository usuarios; private final PasswordEncoder passwordEncoder;
 public CadastroService(ClienteRepository c,ProfissionalRepository p,ServicoRepository s,ConfiguracaoRepository cfg,UsuarioRepository usuarios,PasswordEncoder passwordEncoder){clientes=c;profissionais=p;servicos=s;configs=cfg;this.usuarios=usuarios;this.passwordEncoder=passwordEncoder;}
 @PreAuthorize("hasRole('ADMIN')")
 public List<Cliente> clientes(){return clientes.findAll();}
 @PreAuthorize("hasRole('ADMIN') or (hasRole('CLIENT') and #email == authentication.name)")
 public Cliente clientePorEmail(String email){return clientes.findByEmailIgnoreCase(email).orElseThrow(()->new RegraNegocioException("Perfil de cliente não encontrado."));}
 @PreAuthorize("hasAnyRole('ADMIN','CLIENT')")
 public List<Profissional> profissionais(){return profissionais.findAllWithServicosAndDisponibilidades();}
 @PreAuthorize("hasRole('ADMIN') or (hasRole('PROFESSIONAL') and #email == authentication.name)")
 public Profissional profissionalPorEmail(String email){return profissionais.findByEmailIgnoreCase(email).orElseThrow(()->new RegraNegocioException("Perfil de profissional não encontrado."));}
 @PreAuthorize("hasAnyRole('ADMIN','CLIENT')")
 public List<Servico> servicos(){return servicos.findAll();}
 @PreAuthorize("permitAll()")
 public List<Servico> catalogoPublico(){return servicos.findAll().stream().filter(Servico::isAtivo).toList();}
 @PreAuthorize("hasRole('ADMIN')")
 public Configuracao configuracao(){return configs.findById(1L).orElseThrow();}
 private String email(String e){return e.trim().toLowerCase(Locale.ROOT);}
 @PreAuthorize("hasRole('ADMIN')") @Transactional public void cliente(ClienteForm f){
  if(clientes.existsByEmailIgnoreCase(email(f.email()))) throw new RegraNegocioException("E-mail de cliente já cadastrado.");
  Cliente c=new Cliente();c.setNome(f.nome().trim());c.setEmail(email(f.email()));c.setTelefone(f.telefone());clientes.save(c);
  log.info("client.created id={}",c.getId());
 }
 @PreAuthorize("hasRole('ADMIN')") @Transactional public void profissional(ProfissionalForm f){
  String email=email(f.email());
  if(profissionais.existsByEmailIgnoreCase(email) || usuarios.existsByEmailIgnoreCase(email)) throw new RegraNegocioException("E-mail já associado a um usuário ou profissional.");
  if(f.senha().getBytes(StandardCharsets.UTF_8).length>72) throw new RegraNegocioException("A senha inicial deve ter no máximo 72 bytes em UTF-8.");
  var lista=servicos.findAllById(f.servicoIds()); if(lista.size()!=f.servicoIds().size()) throw new RegraNegocioException("Serviço inválido.");
  Profissional p=new Profissional();p.setNome(f.nome().trim());p.setEmail(email);p.setEspecialidade(f.especialidade());p.setServicos(new HashSet<>(lista));profissionais.save(p);
  Usuario usuario=new Usuario();usuario.setEmail(email);usuario.setSenha(passwordEncoder.encode(f.senha()));usuario.setPapel("PROFESSIONAL");usuarios.save(usuario);
  log.info("professional.created id={}",p.getId());
 }
 @PreAuthorize("hasRole('ADMIN')") @Transactional public void disponibilidade(DisponibilidadeForm f){
  Profissional p=profissionais.lockById(f.profissionalId()).orElseThrow(()->new RegraNegocioException("Profissional não encontrado."));
  if(!f.inicio().isBefore(f.fim())) throw new RegraNegocioException("O fim deve ser posterior ao início.");
  if(p.getDisponibilidades().stream().anyMatch(d->d.getDia()==f.dia() && d.getInicio().isBefore(f.fim()) && d.getFim().isAfter(f.inicio()))) throw new RegraNegocioException("Disponibilidade sobreposta.");
  Disponibilidade d=new Disponibilidade();d.setProfissional(p);d.setDia(f.dia());d.setInicio(f.inicio());d.setFim(f.fim());p.getDisponibilidades().add(d);profissionais.save(p);
  log.info("professional.availability_added professionalId={} day={}",p.getId(),f.dia());
 }
 @PreAuthorize("hasRole('ADMIN')") @Transactional public void servico(ServicoForm f){Servico s=new Servico();s.setNome(f.nome());s.setDescricao(f.descricao());s.setCategoria(f.categoria());s.setDuracaoMin(f.duracaoMin());s.setPreco(f.preco());s.setAtivo(f.ativo());servicos.save(s);log.info("service.created id={} active={}",s.getId(),s.isAtivo());}
 @PreAuthorize("hasRole('ADMIN')") @Transactional public void ativar(Long id,boolean ativo){Servico s=servicos.findById(id).orElseThrow(()->new RegraNegocioException("Serviço não encontrado."));s.setAtivo(ativo);servicos.save(s);log.info("service.active_changed id={} active={}",id,ativo);}
 @PreAuthorize("hasRole('ADMIN')") @Transactional public void configurar(ConfiguracaoForm f){Configuracao c=configuracao();c.setDescontoFidelidadePct(f.descontoFidelidadePct());c.setFidelidadeMinConcluidos(f.fidelidadeMinConcluidos());c.setTaxaPercentual(f.taxaPercentual());c.setTaxaFixa(f.taxaFixa());c.setIntervaloSlotMin(f.intervaloSlotMin());configs.save(c);}
}

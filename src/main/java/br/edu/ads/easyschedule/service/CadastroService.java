package br.edu.ads.easyschedule.service;
import br.edu.ads.easyschedule.dto.CadastroDtos.*;
import br.edu.ads.easyschedule.model.*;
import br.edu.ads.easyschedule.repository.*;
import br.edu.ads.easyschedule.exception.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
@Transactional(readOnly=true)
public class CadastroService {
 private final ClienteRepository clientes; private final ProfissionalRepository profissionais; private final ServicoRepository servicos; private final ConfiguracaoRepository configs;
 public CadastroService(ClienteRepository c,ProfissionalRepository p,ServicoRepository s,ConfiguracaoRepository cfg){clientes=c;profissionais=p;servicos=s;configs=cfg;}
 public List<Cliente> clientes(){return clientes.findAll();}
 public Cliente clientePorEmail(String email){return clientes.findByEmailIgnoreCase(email).orElseThrow(()->new RegraNegocioException("Perfil de cliente não encontrado."));}
 public List<Profissional> profissionais(){return profissionais.findAll();}
 public List<Servico> servicos(){return servicos.findAll();}
 public Configuracao configuracao(){return configs.findById(1L).orElseThrow();}
 private String email(String e){return e.trim().toLowerCase(Locale.ROOT);}
 @Transactional public void cliente(ClienteForm f){
  if(clientes.existsByEmailIgnoreCase(email(f.email()))) throw new RegraNegocioException("E-mail de cliente já cadastrado.");
  Cliente c=new Cliente();c.setNome(f.nome().trim());c.setEmail(email(f.email()));c.setTelefone(f.telefone());clientes.save(c);
 }
 @Transactional public void profissional(ProfissionalForm f){
  if(profissionais.existsByEmailIgnoreCase(email(f.email()))) throw new RegraNegocioException("E-mail de profissional já cadastrado.");
  var lista=servicos.findAllById(f.servicoIds()); if(lista.size()!=f.servicoIds().size()) throw new RegraNegocioException("Serviço inválido.");
  Profissional p=new Profissional();p.setNome(f.nome().trim());p.setEmail(email(f.email()));p.setEspecialidade(f.especialidade());p.setServicos(new HashSet<>(lista));profissionais.save(p);
 }
 @Transactional public void disponibilidade(DisponibilidadeForm f){
  Profissional p=profissionais.lockById(f.profissionalId()).orElseThrow(()->new RegraNegocioException("Profissional não encontrado."));
  if(!f.inicio().isBefore(f.fim())) throw new RegraNegocioException("O fim deve ser posterior ao início.");
  if(p.getDisponibilidades().stream().anyMatch(d->d.getDia()==f.dia() && d.getInicio().isBefore(f.fim()) && d.getFim().isAfter(f.inicio()))) throw new RegraNegocioException("Disponibilidade sobreposta.");
  Disponibilidade d=new Disponibilidade();d.setProfissional(p);d.setDia(f.dia());d.setInicio(f.inicio());d.setFim(f.fim());p.getDisponibilidades().add(d);profissionais.save(p);
 }
 @Transactional public void servico(ServicoForm f){Servico s=new Servico();s.setNome(f.nome());s.setDescricao(f.descricao());s.setCategoria(f.categoria());s.setDuracaoMin(f.duracaoMin());s.setPreco(f.preco());s.setAtivo(f.ativo());servicos.save(s);}
 @Transactional public void ativar(Long id,boolean ativo){Servico s=servicos.findById(id).orElseThrow(()->new RegraNegocioException("Serviço não encontrado."));s.setAtivo(ativo);servicos.save(s);}
 @Transactional public void configurar(ConfiguracaoForm f){Configuracao c=configuracao();c.setDescontoFidelidadePct(f.descontoFidelidadePct());c.setFidelidadeMinConcluidos(f.fidelidadeMinConcluidos());c.setTaxaPercentual(f.taxaPercentual());c.setTaxaFixa(f.taxaFixa());c.setIntervaloSlotMin(f.intervaloSlotMin());configs.save(c);}
}

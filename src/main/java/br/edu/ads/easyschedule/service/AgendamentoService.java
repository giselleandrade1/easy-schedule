package br.edu.ads.easyschedule.service;
import br.edu.ads.easyschedule.model.*;
import br.edu.ads.easyschedule.repository.*;
import br.edu.ads.easyschedule.dto.AgendamentoRequest;
import br.edu.ads.easyschedule.exception.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import java.math.*;
import java.time.*;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Service
@Transactional(readOnly=true)
public class AgendamentoService {
 private static final Logger log=LoggerFactory.getLogger(AgendamentoService.class);
 private final AgendamentoRepository agenda;
 private final ClienteRepository clientes;
 private final ProfissionalRepository profissionais;
 private final ServicoRepository servicos;
 private final ConfiguracaoRepository configs;
 private final Clock clock;
 public AgendamentoService(AgendamentoRepository agenda,ClienteRepository clientes,ProfissionalRepository profissionais,ServicoRepository servicos,ConfiguracaoRepository configs,Clock clock) {
  this.agenda=agenda;this.clientes=clientes;this.profissionais=profissionais;this.servicos=servicos;this.configs=configs;this.clock=clock;
 }
 @PreAuthorize("hasRole('ADMIN')")
 public List<Agendamento> listar() { return agenda.findAllByOrderByDataDescInicioDesc(); }
 @PreAuthorize("hasRole('CLIENT') and #email == authentication.name")
 public List<Agendamento> listarDoCliente(String email) {
  Cliente cliente=clientes.findByEmailIgnoreCase(email).orElseThrow(()->erro("Perfil de cliente não encontrado."));
  return agenda.findAllByClienteIdOrderByDataDescInicioDesc(cliente.getId());
 }
 @PreAuthorize("hasRole('PROFESSIONAL') and #email == authentication.name")
 public List<Agendamento> listarDoProfissional(String email) {
  Profissional profissional=profissionais.findByEmailIgnoreCase(email).orElseThrow(()->erro("Perfil de profissional não encontrado."));
  return agenda.findAllByProfissionalIdOrderByDataDescInicioDesc(profissional.getId());
 }
 @PreAuthorize("hasRole('ADMIN')") @Transactional
 public Agendamento criar(AgendamentoRequest r) {
  if(r.data()==null || r.inicio()==null || !LocalDateTime.of(r.data(),r.inicio()).isAfter(LocalDateTime.now(clock))) throw erro("Não é permitido agendar no passado ou no instante atual.");
  // Ordem global dos locks: cliente, profissional; serializa reservas concorrentes.
  Cliente c=clientes.lockById(r.clienteId()).orElseThrow(()->erro("Cliente não encontrado."));
  Profissional p=profissionais.lockById(r.profissionalId()).orElseThrow(()->erro("Profissional não encontrado."));
  Servico s=servicos.findById(r.servicoId()).orElseThrow(()->erro("Serviço não encontrado."));
  if(!s.isAtivo() || p.getServicos().stream().noneMatch(x->x.getId().equals(s.getId()))) throw erro("O profissional deve oferecer o serviço e ele deve estar ativo.");
  LocalDateTime termino=LocalDateTime.of(r.data(),r.inicio()).plusMinutes(s.getDuracaoMin());
  if(!termino.toLocalDate().equals(r.data())) throw erro("O atendimento deve terminar no mesmo dia.");
  LocalTime fim=termino.toLocalTime();
  boolean disponivel=p.getDisponibilidades().stream().anyMatch(d->d.getDia()==r.data().getDayOfWeek() && !r.inicio().isBefore(d.getInicio()) && !fim.isAfter(d.getFim()));
  if(!disponivel) throw erro("Horário fora da disponibilidade do profissional.");
  Configuracao cfg=configs.findById(1L).orElseThrow(()->erro("Configuração não encontrada."));
  if(r.inicio().getSecond()!=0 || r.inicio().getNano()!=0 || (r.inicio().getHour()*60+r.inicio().getMinute())%cfg.getIntervaloSlotMin()!=0) throw erro("Início deve respeitar o intervalo de slots configurado.");
  if(agenda.conflitos(r.data(),r.inicio(),fim,p.getId(),c.getId())>0) throw erro("Cliente ou profissional já possui agendamento nesse horário.");
  boolean fiel=agenda.countByClienteIdAndStatus(c.getId(),StatusAgendamento.CONCLUIDO)>=cfg.getFidelidadeMinConcluidos();
  Valores valores=calcular(s.getPreco(),cfg,fiel);
  Agendamento a=new Agendamento(); a.setCliente(c);a.setProfissional(p);a.setServico(s);a.setData(r.data());a.setInicio(r.inicio());a.setFim(fim);a.setStatus(StatusAgendamento.PENDENTE);
  a.setValorBruto(valores.bruto());a.setDesconto(valores.desconto());a.setTaxa(valores.taxa());a.setValorLiquido(valores.liquido());a.setPago(false);
  Agendamento salvo=agenda.save(a);
  log.info("appointment.created id={} professionalId={} scheduledAt={}",salvo.getId(),p.getId(),LocalDateTime.of(r.data(),r.inicio()));
  return salvo;
 }
 @PreAuthorize("hasRole('CLIENT') and #email == authentication.name") @Transactional
 public Agendamento criarParaCliente(AgendamentoRequest r,String email) {
  Cliente cliente=clientes.findByEmailIgnoreCase(email).orElseThrow(()->erro("Perfil de cliente não encontrado."));
  return criar(new AgendamentoRequest(cliente.getId(),r.profissionalId(),r.servicoId(),r.data(),r.inicio()));
 }
 public record Valores(BigDecimal bruto,BigDecimal desconto,BigDecimal taxa,BigDecimal liquido) {}
 public static Valores calcular(BigDecimal preco,Configuracao cfg,boolean fiel) {
  BigDecimal bruto=moeda(preco);
  BigDecimal desconto=fiel?moeda(bruto.multiply(cfg.getDescontoFidelidadePct()).divide(BigDecimal.valueOf(100))):new BigDecimal("0.00");
  BigDecimal base=bruto.subtract(desconto);
  BigDecimal taxa=moeda(base.multiply(cfg.getTaxaPercentual()).divide(BigDecimal.valueOf(100)).add(cfg.getTaxaFixa()));
  return new Valores(bruto,desconto,taxa,moeda(base.subtract(taxa)));
 }
 private static BigDecimal moeda(BigDecimal v) { return v.setScale(2,RoundingMode.HALF_UP); }
 @PreAuthorize("hasRole('ADMIN')") @Transactional
 public Agendamento alterarStatus(Long id,StatusAgendamento novo) {
  Agendamento a=agenda.lockById(id).orElseThrow(()->erro("Agendamento não encontrado."));
  return aplicarStatus(a,novo);
 }
 @PreAuthorize("hasRole('PROFESSIONAL')") @Transactional
 public Agendamento alterarStatusDoProfissional(Long id,StatusAgendamento novo,String email) {
  Agendamento a=agenda.lockById(id).orElseThrow(()->erro("Agendamento não encontrado."));
  if(!a.getProfissional().getEmail().equalsIgnoreCase(email)) throw erro("Você só pode alterar seus próprios agendamentos.");
  return aplicarStatus(a,novo);
 }
 private Agendamento aplicarStatus(Agendamento a,StatusAgendamento novo) {
  boolean permitido=(a.getStatus()==StatusAgendamento.PENDENTE && (novo==StatusAgendamento.CONFIRMADO || novo==StatusAgendamento.CANCELADO)) || (a.getStatus()==StatusAgendamento.CONFIRMADO && (novo==StatusAgendamento.CONCLUIDO || novo==StatusAgendamento.CANCELADO));
  if(!permitido) throw erro("Transição de status não permitida. Estados finais são bloqueados.");
  if(novo==StatusAgendamento.CANCELADO && a.isPago()) throw erro("Estorne o pagamento antes de cancelar.");
  StatusAgendamento anterior=a.getStatus();
  a.setStatus(novo);
  Agendamento salvo=agenda.save(a);
  log.info("appointment.status_changed id={} from={} to={}",a.getId(),anterior,novo);
  return salvo;
 }
 @PreAuthorize("hasRole('ADMIN')") @Transactional
 public void pagamento(Long id,boolean pago) {
  Agendamento a=agenda.lockById(id).orElseThrow(()->erro("Agendamento não encontrado."));
  if(a.getStatus()==StatusAgendamento.CANCELADO) throw erro("Agendamento cancelado não pode receber pagamento.");
  a.setPago(pago);
  agenda.save(a);
  log.info("appointment.payment_changed id={} paid={}",a.getId(),pago);
 }
 private RegraNegocioException erro(String m) { return new RegraNegocioException(m); }
}

package br.edu.ads.easyschedule.service;
import br.edu.ads.easyschedule.dto.AgendamentoRequest;
import br.edu.ads.easyschedule.exception.RegraNegocioException;
import br.edu.ads.easyschedule.model.*;
import br.edu.ads.easyschedule.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {
 @Mock AgendamentoRepository agenda; @Mock ClienteRepository clientes; @Mock ProfissionalRepository profissionais; @Mock ServicoRepository servicos; @Mock ConfiguracaoRepository configs;
 AgendamentoService service; Cliente cliente; Profissional profissional; Servico servico; Configuracao cfg;
 final LocalDate data=LocalDate.of(2030,1,7);
 @BeforeEach void setup(){
  service=new AgendamentoService(agenda,clientes,profissionais,servicos,configs,Clock.fixed(Instant.parse("2030-01-01T12:00:00Z"),ZoneOffset.UTC));
  cliente=new Cliente();cliente.setId(1L);profissional=new Profissional();profissional.setId(1L);servico=new Servico();servico.setId(1L);servico.setAtivo(true);servico.setDuracaoMin(30);servico.setPreco(new BigDecimal("100.00"));profissional.getServicos().add(servico);
  Disponibilidade d=new Disponibilidade();d.setDia(DayOfWeek.MONDAY);d.setInicio(LocalTime.of(8,0));d.setFim(LocalTime.of(18,0));profissional.getDisponibilidades().add(d);
  cfg=new Configuracao();cfg.setDescontoFidelidadePct(new BigDecimal("10"));cfg.setFidelidadeMinConcluidos(3);cfg.setTaxaPercentual(new BigDecimal("5"));cfg.setTaxaFixa(new BigDecimal("2"));cfg.setIntervaloSlotMin(15);
 }
 void entidades(){when(clientes.lockById(1L)).thenReturn(Optional.of(cliente));when(profissionais.lockById(1L)).thenReturn(Optional.of(profissional));when(servicos.findById(1L)).thenReturn(Optional.of(servico));}
 void config(){when(configs.findById(1L)).thenReturn(Optional.of(cfg));}
 AgendamentoRequest request(int hora,int minuto){return new AgendamentoRequest(1L,1L,1L,data,LocalTime.of(hora,minuto));}
 @Test void rejeitaPassado(){assertThrows(RegraNegocioException.class,()->service.criar(new AgendamentoRequest(1L,1L,1L,LocalDate.of(2029,1,1),LocalTime.NOON)));verifyNoInteractions(agenda);}
 @Test void rejeitaForaDaDisponibilidade(){entidades();assertThrows(RegraNegocioException.class,()->service.criar(request(18,0)));}
 @Test void rejeitaServicoInativo(){entidades();servico.setAtivo(false);assertThrows(RegraNegocioException.class,()->service.criar(request(9,0)));}
 @Test void rejeitaServicoNaoOferecido(){entidades();profissional.getServicos().clear();assertThrows(RegraNegocioException.class,()->service.criar(request(9,0)));}
 @Test void rejeitaConflitoClienteOuProfissional(){entidades();config();when(agenda.conflitos(data,LocalTime.of(9,0),LocalTime.of(9,30),1L,1L)).thenReturn(1L);assertThrows(RegraNegocioException.class,()->service.criar(request(9,0)));verify(agenda,never()).save(any());}
 @Test void rejeitaSlotDesalinhado(){entidades();config();assertThrows(RegraNegocioException.class,()->service.criar(request(9,7)));}
 @Test void criaComFidelidade(){entidades();config();when(agenda.countByClienteIdAndStatus(1L,StatusAgendamento.CONCLUIDO)).thenReturn(3L);when(agenda.save(any())).thenAnswer(i->i.getArgument(0));var a=service.criar(request(9,0));assertEquals(StatusAgendamento.PENDENTE,a.getStatus());assertEquals(new BigDecimal("10.00"),a.getDesconto());assertEquals(new BigDecimal("6.50"),a.getTaxa());assertEquals(new BigDecimal("83.50"),a.getValorLiquido());assertEquals(LocalTime.of(9,30),a.getFim());assertFalse(a.isPago());}
 @Test void financeiroSemFidelidade(){var v=AgendamentoService.calcular(new BigDecimal("100"),cfg,false);assertEquals(new BigDecimal("0.00"),v.desconto());assertEquals(new BigDecimal("7.00"),v.taxa());assertEquals(new BigDecimal("93.00"),v.liquido());}
 @Test void arredondaCentavos(){var v=AgendamentoService.calcular(new BigDecimal("19.99"),cfg,true);assertEquals(new BigDecimal("2.00"),v.desconto());assertEquals(new BigDecimal("2.90"),v.taxa());assertEquals(new BigDecimal("15.09"),v.liquido());}
 @Test void matrizCompletaDeTransicoes(){for(var origem:StatusAgendamento.values())for(var destino:StatusAgendamento.values()){
  Agendamento a=new Agendamento();a.setStatus(origem);when(agenda.lockById(1L)).thenReturn(Optional.of(a));
  boolean permitido=origem==StatusAgendamento.PENDENTE&&(destino==StatusAgendamento.CONFIRMADO||destino==StatusAgendamento.CANCELADO)||origem==StatusAgendamento.CONFIRMADO&&(destino==StatusAgendamento.CONCLUIDO||destino==StatusAgendamento.CANCELADO);
  if(permitido){when(agenda.save(any())).thenAnswer(i->i.getArgument(0));assertEquals(destino,service.alterarStatus(1L,destino).getStatus());}else assertThrows(RegraNegocioException.class,()->service.alterarStatus(1L,destino));
 }}
 @Test void exigeEstornoAntesDeCancelar(){Agendamento a=new Agendamento();a.setStatus(StatusAgendamento.CONFIRMADO);a.setPago(true);when(agenda.lockById(1L)).thenReturn(Optional.of(a));assertThrows(RegraNegocioException.class,()->service.alterarStatus(1L,StatusAgendamento.CANCELADO));}
 @Test void profissionalSoAlteraPropriaAgenda(){Agendamento a=new Agendamento();a.setStatus(StatusAgendamento.PENDENTE);profissional.setEmail("pro@example.com");a.setProfissional(profissional);when(agenda.lockById(1L)).thenReturn(Optional.of(a));assertThrows(RegraNegocioException.class,()->service.alterarStatusDoProfissional(1L,StatusAgendamento.CONFIRMADO,"outro@example.com"));verify(agenda,never()).save(any());}
 @Test void profissionalPodeConfirmarPropriaAgenda(){Agendamento a=new Agendamento();a.setStatus(StatusAgendamento.PENDENTE);profissional.setEmail("pro@example.com");a.setProfissional(profissional);when(agenda.lockById(1L)).thenReturn(Optional.of(a));when(agenda.save(any())).thenAnswer(i->i.getArgument(0));assertEquals(StatusAgendamento.CONFIRMADO,service.alterarStatusDoProfissional(1L,StatusAgendamento.CONFIRMADO,"PRO@example.com").getStatus());}
 @Test void clienteNaoPodeEscolherOutraContaAoCriarAgendamento(){entidades();config();when(clientes.findByEmailIgnoreCase("dono@example.com")).thenReturn(Optional.of(cliente));when(agenda.save(any())).thenAnswer(i->i.getArgument(0));AgendamentoRequest adulterado=new AgendamentoRequest(99L,1L,1L,data,LocalTime.of(9,0));service.criarParaCliente(adulterado,"dono@example.com");verify(clientes).lockById(1L);verify(clientes,never()).lockById(99L);}
}

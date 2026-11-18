package br.edu.ads.easyschedule.controller;
import br.edu.ads.easyschedule.service.*;
import br.edu.ads.easyschedule.dto.*;
import br.edu.ads.easyschedule.dto.CadastroDtos.*;
import br.edu.ads.easyschedule.model.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.security.core.Authentication;
import org.springframework.http.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
@Controller
public class WebController {
 private final CadastroService cadastro;private final AgendamentoService agenda;private final Clock clock;
 public WebController(CadastroService c,AgendamentoService a,Clock clock){cadastro=c;agenda=a;this.clock=clock;}
 @GetMapping("/health") @ResponseBody public ResponseEntity<Void> health(){return ResponseEntity.ok().build();}
 @GetMapping("/login") public String login(){return "login";}
 @GetMapping("/cliente") public String areaCliente(Authentication auth,Model m){
  Cliente cliente=cadastro.clientePorEmail(auth.getName());
  m.addAttribute("cliente",cliente);m.addAttribute("agendamentos",agenda.listarDoCliente(cliente.getId()));
  m.addAttribute("profissionais",cadastro.profissionais());m.addAttribute("servicos",cadastro.servicos().stream().filter(Servico::isAtivo).toList());
  return "cliente";
 }
 @PostMapping("/cliente/agendamentos") public String agendamentoCliente(@Valid @ModelAttribute AgendamentoRequest f,Authentication auth,RedirectAttributes ra){
  Cliente cliente=cadastro.clientePorEmail(auth.getName());
  agenda.criar(new AgendamentoRequest(cliente.getId(),f.profissionalId(),f.servicoId(),f.data(),f.inicio()));
  return ok(ra,"Solicitação de agendamento criada.","/cliente");
 }
 @GetMapping("/") public String dashboard(Model m){var lista=agenda.listar();m.addAttribute("total",lista.size());m.addAttribute("hoje",lista.stream().filter(a->a.getData().equals(LocalDate.now(clock))).count());m.addAttribute("pendentes",lista.stream().filter(a->a.getStatus()==StatusAgendamento.PENDENTE).count());m.addAttribute("clientesTotal",cadastro.clientes().size());m.addAttribute("recebido",soma(lista.stream().filter(a->a.isPago() && a.getStatus()!=StatusAgendamento.CANCELADO).toList()));m.addAttribute("agendamentos",lista.stream().limit(8).toList());return "dashboard";}
 @GetMapping({"/agenda","/agendamentos"}) public String agendamentos(@RequestParam(required=false) LocalDate data,Model m,jakarta.servlet.http.HttpServletRequest req){var lista=agenda.listar();m.addAttribute("agendamentos",data==null?lista:lista.stream().filter(a->a.getData().equals(data)).toList());m.addAttribute("dataFiltro",data);m.addAttribute("clientes",cadastro.clientes());m.addAttribute("profissionais",cadastro.profissionais());m.addAttribute("servicos",cadastro.servicos().stream().filter(Servico::isAtivo).toList());return req.getRequestURI().equals("/agenda")?"agenda":"agendamentos";}
 @PostMapping("/agendamentos") public String criar(@Valid @ModelAttribute AgendamentoRequest f,RedirectAttributes ra){agenda.criar(f);return ok(ra,"Agendamento criado.","/agendamentos");}
 @PostMapping("/agendamentos/{id}/status") public String status(@PathVariable Long id,@RequestParam StatusAgendamento status,RedirectAttributes ra){agenda.alterarStatus(id,status);return ok(ra,"Status atualizado.","/agendamentos");}
 @PostMapping("/agendamentos/{id}/pagamento") public String pagamento(@PathVariable Long id,@RequestParam boolean pago,RedirectAttributes ra){agenda.pagamento(id,pago);return ok(ra,"Pagamento atualizado.","/financeiro");}
 @GetMapping("/clientes") public String clientes(Model m){m.addAttribute("clientes",cadastro.clientes());return "clientes";}
 @PostMapping("/clientes") public String cliente(@Valid @ModelAttribute ClienteForm f,RedirectAttributes ra){cadastro.cliente(f);return ok(ra,"Cliente cadastrado.","/clientes");}
 @GetMapping("/profissionais") public String profissionais(Model m){m.addAttribute("profissionais",cadastro.profissionais());m.addAttribute("servicos",cadastro.servicos());m.addAttribute("dias",DayOfWeek.values());return "profissionais";}
 @PostMapping("/profissionais") public String profissional(@Valid @ModelAttribute ProfissionalForm f,RedirectAttributes ra){cadastro.profissional(f);return ok(ra,"Profissional cadastrado.","/profissionais");}
 @PostMapping("/profissionais/disponibilidade") public String disponibilidade(@Valid @ModelAttribute DisponibilidadeForm f,RedirectAttributes ra){cadastro.disponibilidade(f);return ok(ra,"Disponibilidade adicionada.","/profissionais");}
 @GetMapping("/servicos") public String servicos(Model m){m.addAttribute("servicos",cadastro.servicos());return "servicos";}
 @PostMapping("/servicos") public String servico(@Valid @ModelAttribute ServicoForm f,RedirectAttributes ra){cadastro.servico(f);return ok(ra,"Serviço cadastrado.","/servicos");}
 @PostMapping("/servicos/{id}/ativo") public String ativo(@PathVariable Long id,@RequestParam boolean ativo,RedirectAttributes ra){cadastro.ativar(id,ativo);return ok(ra,"Serviço atualizado.","/servicos");}
 @GetMapping({"/financeiro","/relatorios"}) public String financeiro(Model m,jakarta.servlet.http.HttpServletRequest req){var lista=agenda.listar();var validos=lista.stream().filter(a->a.getStatus()!=StatusAgendamento.CANCELADO).toList();m.addAttribute("agendamentos",lista);m.addAttribute("recebido",soma(validos.stream().filter(Agendamento::isPago).toList()));m.addAttribute("aReceber",soma(validos.stream().filter(a->!a.isPago()).toList()));m.addAttribute("taxas",validos.stream().filter(Agendamento::isPago).map(Agendamento::getTaxa).reduce(BigDecimal.ZERO,BigDecimal::add));return req.getRequestURI().equals("/financeiro")?"financeiro":"relatorios";}
 @GetMapping("/configuracoes") public String configs(Model m){m.addAttribute("config",cadastro.configuracao());return "configuracoes";}
 @PostMapping("/configuracoes") public String configurar(@Valid @ModelAttribute ConfiguracaoForm f,RedirectAttributes ra){cadastro.configurar(f);return ok(ra,"Configurações salvas. Valores anteriores foram preservados.","/configuracoes");}
 @GetMapping("/relatorios/exportar") public ResponseEntity<byte[]> csv(){StringBuilder s=new StringBuilder("\uFEFFID;Cliente;Profissional;Serviço;Data;Início;Fim;Status;Bruto;Desconto;Taxa;Líquido;Pago\r\n");for(var a:agenda.listar()){s.append(String.join(";",List.of(a.getId().toString(),celula(a.getCliente().getNome()),celula(a.getProfissional().getNome()),celula(a.getServico().getNome()),a.getData().toString(),a.getInicio().toString(),a.getFim().toString(),a.getStatus().name(),a.getValorBruto().toPlainString(),a.getDesconto().toPlainString(),a.getTaxa().toPlainString(),a.getValorLiquido().toPlainString(),a.isPago()?"Sim":"Não"))).append("\r\n");}return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=agendamentos.csv").contentType(new MediaType("text","csv",StandardCharsets.UTF_8)).body(s.toString().getBytes(StandardCharsets.UTF_8));}
 private String celula(String s){if(s.matches("^[=+@\\-\\t\\r\\n].*"))s="'"+s;return "\""+s.replace("\"","\"\"")+"\"";}
 private BigDecimal soma(List<Agendamento> lista){return lista.stream().map(Agendamento::getValorLiquido).reduce(BigDecimal.ZERO,BigDecimal::add);}
 private String ok(RedirectAttributes ra,String msg,String rota){ra.addFlashAttribute("sucesso",msg);return "redirect:"+rota;}
 @GetMapping("/acesso-negado") public ModelAndView acessoNegado(){return erro("Você não tem permissão para acessar este recurso.",HttpStatus.FORBIDDEN);}
 @GetMapping("/error") public ModelAndView error(jakarta.servlet.http.HttpServletRequest req){
  Object codigo=req.getAttribute("jakarta.servlet.error.status_code");
  int status=codigo instanceof Number n?n.intValue():HttpStatus.INTERNAL_SERVER_ERROR.value();
  HttpStatus httpStatus=HttpStatus.resolve(status);
  if(httpStatus==null) httpStatus=HttpStatus.INTERNAL_SERVER_ERROR;
  String mensagem=httpStatus==HttpStatus.NOT_FOUND?"A página solicitada não foi encontrada.":"Não foi possível concluir a solicitação.";
  return erro(mensagem,httpStatus);
 }
 private ModelAndView erro(String mensagem,HttpStatus status){ModelAndView m=new ModelAndView("erro");m.addObject("mensagem",mensagem);m.setStatus(status);return m;}
}

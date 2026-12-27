package br.edu.ads.easyschedule.controller;

import br.edu.ads.easyschedule.dto.AgendamentoRequest;
import br.edu.ads.easyschedule.dto.CadastroDtos.ClienteForm;
import br.edu.ads.easyschedule.dto.CadastroDtos.ConfiguracaoForm;
import br.edu.ads.easyschedule.dto.CadastroDtos.DisponibilidadeForm;
import br.edu.ads.easyschedule.dto.CadastroDtos.ProfissionalForm;
import br.edu.ads.easyschedule.dto.CadastroDtos.ServicoForm;
import br.edu.ads.easyschedule.model.Agendamento;
import br.edu.ads.easyschedule.model.Cliente;
import br.edu.ads.easyschedule.model.Profissional;
import br.edu.ads.easyschedule.model.Servico;
import br.edu.ads.easyschedule.model.StatusAgendamento;
import br.edu.ads.easyschedule.service.AgendamentoService;
import br.edu.ads.easyschedule.service.CadastroService;
import br.edu.ads.easyschedule.service.FinanceiroService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WebController {
    private final CadastroService cadastro;
    private final AgendamentoService agenda;
    private final FinanceiroService financeiro;
    private final Clock clock;
    private final String contatoPublico;

    public WebController(
            CadastroService cadastro,
            AgendamentoService agenda,
            FinanceiroService financeiro,
            Clock clock,
            @Value("${PUBLIC_CONTACT_EMAIL:}") String contatoPublico) {
        this.cadastro = cadastro;
        this.agenda = agenda;
        this.financeiro = financeiro;
        this.clock = clock;
        this.contatoPublico = contatoPublico.trim();
    }

    @GetMapping("/health")
    @ResponseBody
    public ResponseEntity<Void> health() {
        return ResponseEntity.ok().build();
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        return authentication != null
                        && authentication.isAuthenticated()
                        && !(authentication instanceof AnonymousAuthenticationToken)
                ? "redirect:/painel"
                : "login";
    }

    @GetMapping("/painel")
    public String painel(Authentication authentication) {
        boolean cliente = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CLIENT"));
        boolean profissional = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_PROFESSIONAL"));
        boolean administrador = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (cliente) {
            return "redirect:/cliente";
        }
        if (profissional) {
            return "redirect:/profissional";
        }
        return administrador ? "redirect:/admin" : "redirect:/acesso-negado";
    }

    @GetMapping("/cliente")
    public String areaCliente(Authentication auth, Model model) {
        Cliente cliente = cadastro.clientePorEmail(auth.getName());
        model.addAttribute("cliente", cliente);
        model.addAttribute("agendamentos", agenda.listarDoCliente(auth.getName()));
        model.addAttribute("profissionais", cadastro.profissionais());
        model.addAttribute("servicos", cadastro.servicos().stream().filter(Servico::isAtivo).toList());
        model.addAttribute("dataMinima", LocalDate.now(clock));
        return "cliente";
    }

    @GetMapping("/profissional")
    public String areaProfissional(Authentication auth, Model model) {
        Profissional profissional = cadastro.profissionalPorEmail(auth.getName());
        model.addAttribute("profissional", profissional);
        model.addAttribute("agendamentos", agenda.listarDoProfissional(auth.getName()));
        return "profissional";
    }

    @PostMapping("/profissional/agendamentos/{id}/status")
    public String statusProfissional(
            @PathVariable Long id,
            @RequestParam StatusAgendamento status,
            Authentication auth,
            RedirectAttributes attributes) {
        agenda.alterarStatusDoProfissional(id, status, auth.getName());
        return sucesso(attributes, "Status atualizado.", "/profissional");
    }

    @PostMapping("/cliente/agendamentos")
    public String agendamentoCliente(
            @Valid @ModelAttribute AgendamentoRequest formulario,
            Authentication auth,
            RedirectAttributes attributes) {
        agenda.criarParaCliente(formulario, auth.getName());
        return sucesso(attributes, "Solicitação de agendamento criada.", "/cliente");
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("servicos", cadastro.catalogoPublico());
        model.addAttribute("contatoPublico", contatoPublico);
        return "home";
    }

    @GetMapping("/servicos-publicos")
    public String catalogoPublico() {
        return "redirect:/#servicos";
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        List<Agendamento> lista = agenda.listar();
        LocalDate hoje = LocalDate.now(clock);
        LocalDateTime agora = LocalDateTime.now(clock);
        FinanceiroService.Resumo resumo = financeiro.resumir(lista);
        List<Agendamento> proximos = lista.stream()
                .filter(agendamento -> agendamento.getStatus() == StatusAgendamento.PENDENTE
                        || agendamento.getStatus() == StatusAgendamento.CONFIRMADO)
                .filter(agendamento -> !LocalDateTime.of(agendamento.getData(), agendamento.getInicio())
                        .isBefore(agora))
                .sorted(Comparator.comparing(Agendamento::getData).thenComparing(Agendamento::getInicio))
                .limit(8)
                .toList();
        model.addAttribute("hoje", lista.stream()
                .filter(agendamento -> agendamento.getData().equals(hoje)
                        && agendamento.getStatus() != StatusAgendamento.CANCELADO)
                .count());
        model.addAttribute("pendentes", lista.stream()
                .filter(agendamento -> agendamento.getStatus() == StatusAgendamento.PENDENTE)
                .count());
        model.addAttribute("cancelamentos", lista.stream()
                .filter(agendamento -> agendamento.getStatus() == StatusAgendamento.CANCELADO)
                .count());
        model.addAttribute("clientesTotal", cadastro.clientes().size());
        model.addAttribute("profissionaisTotal", cadastro.profissionais().size());
        model.addAttribute("receitaPrevista", resumo.previsto());
        model.addAttribute("receitaRealizada", resumo.realizado());
        model.addAttribute("agendamentos", proximos);
        return "dashboard";
    }

    @GetMapping({"/agenda", "/agendamentos"})
    public String agendamentos(
            @RequestParam(required = false) LocalDate data,
            Model model,
            HttpServletRequest request) {
        List<Agendamento> lista = agenda.listar();
        model.addAttribute("agendamentos", data == null
                ? lista
                : lista.stream().filter(agendamento -> agendamento.getData().equals(data)).toList());
        model.addAttribute("dataFiltro", data);
        model.addAttribute("clientes", cadastro.clientes());
        model.addAttribute("profissionais", cadastro.profissionais());
        model.addAttribute("servicos", cadastro.servicos().stream().filter(Servico::isAtivo).toList());
        return request.getRequestURI().equals("/agenda") ? "agenda" : "agendamentos";
    }

    @PostMapping("/agendamentos")
    public String criar(
            @Valid @ModelAttribute AgendamentoRequest formulario,
            RedirectAttributes attributes) {
        agenda.criar(formulario);
        return sucesso(attributes, "Agendamento criado.", "/agendamentos");
    }

    @PostMapping("/agendamentos/{id}/status")
    public String status(
            @PathVariable Long id,
            @RequestParam StatusAgendamento status,
            RedirectAttributes attributes) {
        agenda.alterarStatus(id, status);
        return sucesso(attributes, "Status atualizado.", "/agendamentos");
    }

    @PostMapping("/agendamentos/{id}/pagamento")
    public String pagamento(
            @PathVariable Long id,
            @RequestParam boolean pago,
            RedirectAttributes attributes) {
        agenda.pagamento(id, pago);
        return sucesso(attributes, "Pagamento atualizado.", "/financeiro");
    }

    @GetMapping("/clientes")
    public String clientes(Model model) {
        model.addAttribute("clientes", cadastro.clientes());
        return "clientes";
    }

    @PostMapping("/clientes")
    public String cliente(
            @Valid @ModelAttribute ClienteForm formulario,
            RedirectAttributes attributes) {
        cadastro.cliente(formulario);
        return sucesso(attributes, "Cliente cadastrado.", "/clientes");
    }

    @GetMapping("/profissionais")
    public String profissionais(Model model) {
        model.addAttribute("profissionais", cadastro.profissionais());
        model.addAttribute("servicos", cadastro.servicos());
        model.addAttribute("dias", DayOfWeek.values());
        return "profissionais";
    }

    @PostMapping("/profissionais")
    public String profissional(
            @Valid @ModelAttribute ProfissionalForm formulario,
            RedirectAttributes attributes) {
        cadastro.profissional(formulario);
        return sucesso(attributes, "Profissional cadastrado.", "/profissionais");
    }

    @PostMapping("/profissionais/disponibilidade")
    public String disponibilidade(
            @Valid @ModelAttribute DisponibilidadeForm formulario,
            RedirectAttributes attributes) {
        cadastro.disponibilidade(formulario);
        return sucesso(attributes, "Disponibilidade adicionada.", "/profissionais");
    }

    @GetMapping("/servicos")
    public String servicos(Model model) {
        model.addAttribute("servicos", cadastro.servicos());
        return "servicos";
    }

    @PostMapping("/servicos")
    public String servico(
            @Valid @ModelAttribute ServicoForm formulario,
            RedirectAttributes attributes) {
        cadastro.servico(formulario);
        return sucesso(attributes, "Serviço cadastrado.", "/servicos");
    }

    @PostMapping("/servicos/{id}/ativo")
    public String ativo(
            @PathVariable Long id,
            @RequestParam boolean ativo,
            RedirectAttributes attributes) {
        cadastro.ativar(id, ativo);
        return sucesso(attributes, "Serviço atualizado.", "/servicos");
    }

    @GetMapping({"/financeiro", "/relatorios"})
    public String financeiro(Model model, HttpServletRequest request) {
        List<Agendamento> lista = agenda.listar();
        FinanceiroService.Resumo resumo = financeiro.resumir(lista);
        model.addAttribute("agendamentos", lista);
        model.addAttribute("previsto", resumo.previsto());
        model.addAttribute("realizado", resumo.realizado());
        model.addAttribute("pago", resumo.pago());
        model.addAttribute("aReceber", resumo.aReceber());
        model.addAttribute("taxasPagas", resumo.taxasPagas());
        return request.getRequestURI().equals("/financeiro") ? "financeiro" : "relatorios";
    }

    @GetMapping("/configuracoes")
    public String configs(Model model) {
        model.addAttribute("config", cadastro.configuracao());
        return "configuracoes";
    }

    @PostMapping("/configuracoes")
    public String configurar(
            @Valid @ModelAttribute ConfiguracaoForm formulario,
            RedirectAttributes attributes) {
        cadastro.configurar(formulario);
        return sucesso(attributes, "Configurações salvas. Valores anteriores foram preservados.", "/configuracoes");
    }

    @GetMapping("/relatorios/exportar")
    public ResponseEntity<byte[]> csv() {
        StringBuilder csv = new StringBuilder(
                "\uFEFFID;Cliente;Profissional;Serviço;Data;Início;Fim;Status;Bruto;Desconto;Taxa;Líquido;Pago\r\n");
        for (Agendamento agendamento : agenda.listar()) {
            csv.append(String.join(";", List.of(
                    agendamento.getId().toString(),
                    celula(agendamento.getCliente().getNome()),
                    celula(agendamento.getProfissional().getNome()),
                    celula(agendamento.getServico().getNome()),
                    agendamento.getData().toString(),
                    agendamento.getInicio().toString(),
                    agendamento.getFim().toString(),
                    agendamento.getStatus().name(),
                    agendamento.getValorBruto().toPlainString(),
                    agendamento.getDesconto().toPlainString(),
                    agendamento.getTaxa().toPlainString(),
                    agendamento.getValorLiquido().toPlainString(),
                    agendamento.isPago() ? "Sim" : "Não")))
                    .append("\r\n");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=agendamentos.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String celula(String valor) {
        if (valor.matches("^[=+@\\-\\t\\r\\n].*")) {
            valor = "'" + valor;
        }
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }

    private String sucesso(RedirectAttributes attributes, String mensagem, String rota) {
        attributes.addFlashAttribute("sucesso", mensagem);
        return "redirect:" + rota;
    }

    @GetMapping("/acesso-negado")
    public ModelAndView acessoNegado() {
        return erro("Você não tem permissão para acessar este recurso.", HttpStatus.FORBIDDEN);
    }

    @GetMapping("/error")
    public ModelAndView error(HttpServletRequest request) {
        Object codigo = request.getAttribute("jakarta.servlet.error.status_code");
        int status = codigo instanceof Number numero
                ? numero.intValue()
                : HttpStatus.INTERNAL_SERVER_ERROR.value();
        HttpStatus httpStatus = HttpStatus.resolve(status);
        if (httpStatus == null) {
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        String mensagem = httpStatus == HttpStatus.NOT_FOUND
                ? "A página solicitada não foi encontrada."
                : "Não foi possível concluir a solicitação.";
        return erro(mensagem, httpStatus);
    }

    private ModelAndView erro(String mensagem, HttpStatus status) {
        ModelAndView model = new ModelAndView("erro");
        model.addObject("mensagem", mensagem);
        model.setStatus(status);
        return model;
    }
}

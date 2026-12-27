package br.edu.ads.easyschedule;

import br.edu.ads.easyschedule.dto.AgendamentoRequest;
import br.edu.ads.easyschedule.exception.RegraNegocioException;
import br.edu.ads.easyschedule.model.Cliente;
import br.edu.ads.easyschedule.model.Profissional;
import br.edu.ads.easyschedule.model.Servico;
import br.edu.ads.easyschedule.repository.ClienteRepository;
import br.edu.ads.easyschedule.repository.ProfissionalRepository;
import br.edu.ads.easyschedule.repository.ServicoRepository;
import br.edu.ads.easyschedule.service.AgendamentoService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@SpringBootTest
@ActiveProfiles("test")
class AgendamentoConcurrencyTest {
    @Autowired private AgendamentoService agendamentoService;
    @Autowired private ClienteRepository clientes;
    @Autowired private ProfissionalRepository profissionais;
    @Autowired private ServicoRepository servicos;

    @Test
    void somenteUmaReservaConcorrenteParaOMesmoProfissionalEHorarioEConfirmada() throws Exception {
        Profissional profissional = profissionais.findByEmailIgnoreCase("mariana@example.com").orElseThrow();
        Servico servico = servicos.findAll().stream()
                .filter(Servico::isAtivo)
                .filter(item -> profissional.getServicos().stream().anyMatch(p -> p.getId().equals(item.getId())))
                .findFirst()
                .orElseThrow();
        LocalDate data = LocalDate.now(ZoneId.of("America/Sao_Paulo"))
                .plusWeeks(2)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        Cliente primeiroCliente = novoCliente();
        Cliente segundoCliente = novoCliente();
        AgendamentoRequest primeiraReserva = new AgendamentoRequest(
                primeiroCliente.getId(), profissional.getId(), servico.getId(), data, LocalTime.of(10, 0));
        AgendamentoRequest segundaReserva = new AgendamentoRequest(
                segundoCliente.getId(), profissional.getId(), servico.getId(), data, LocalTime.of(10, 0));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch prontos = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        try {
            Future<Boolean> primeira = executor.submit(() -> reservar(primeiraReserva, prontos, iniciar));
            Future<Boolean> segunda = executor.submit(() -> reservar(segundaReserva, prontos, iniciar));
            prontos.await();
            iniciar.countDown();
            assertNotEquals(primeira.get(), segunda.get());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean reservar(AgendamentoRequest reserva, CountDownLatch prontos, CountDownLatch iniciar)
            throws InterruptedException {
        var contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "admin@easyschedule.app", "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        SecurityContextHolder.setContext(contexto);
        try {
            prontos.countDown();
            iniciar.await();
            agendamentoService.criar(reserva);
            return true;
        } catch (RegraNegocioException conflito) {
            return false;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private Cliente novoCliente() {
        String identificador = UUID.randomUUID().toString();
        Cliente cliente = new Cliente();
        cliente.setNome("Teste de concorrência");
        cliente.setEmail("concorrencia-" + identificador + "@example.com");
        return clientes.save(cliente);
    }
}

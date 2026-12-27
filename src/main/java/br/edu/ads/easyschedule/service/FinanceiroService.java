package br.edu.ads.easyschedule.service;

import br.edu.ads.easyschedule.model.Agendamento;
import br.edu.ads.easyschedule.model.StatusAgendamento;
import java.math.BigDecimal;
import java.util.List;
import java.util.function.Predicate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
public class FinanceiroService {
    @PreAuthorize("hasRole('ADMIN')")
    public Resumo resumir(List<Agendamento> agendamentos) {
        BigDecimal previsto = soma(agendamentos, a ->
                a.getStatus() == StatusAgendamento.PENDENTE || a.getStatus() == StatusAgendamento.CONFIRMADO);
        BigDecimal realizado = soma(agendamentos, a -> a.getStatus() == StatusAgendamento.CONCLUIDO);
        BigDecimal pago = soma(agendamentos, a ->
                a.getStatus() != StatusAgendamento.CANCELADO && a.isPago());
        BigDecimal aReceber = soma(agendamentos, a ->
                a.getStatus() == StatusAgendamento.CONCLUIDO && !a.isPago());
        BigDecimal taxasPagas = agendamentos.stream()
                .filter(a -> a.getStatus() == StatusAgendamento.CONCLUIDO && a.isPago())
                .map(Agendamento::getTaxa)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Resumo(previsto, realizado, pago, aReceber, taxasPagas);
    }

    private BigDecimal soma(List<Agendamento> agendamentos, Predicate<Agendamento> filtro) {
        return agendamentos.stream()
                .filter(filtro)
                .map(Agendamento::getValorLiquido)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record Resumo(
            BigDecimal previsto,
            BigDecimal realizado,
            BigDecimal pago,
            BigDecimal aReceber,
            BigDecimal taxasPagas) {}
}

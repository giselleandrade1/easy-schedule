package br.edu.ads.easyschedule.service;

import br.edu.ads.easyschedule.model.Agendamento;
import br.edu.ads.easyschedule.model.StatusAgendamento;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FinanceiroServiceTest {
    private final FinanceiroService service = new FinanceiroService();

    @Test
    void separaPrevisaoReceitaRealizadaEPagamentos() {
        Agendamento pendentePago = agendamento(StatusAgendamento.PENDENTE, true, "20.00", "1.00");
        Agendamento confirmado = agendamento(StatusAgendamento.CONFIRMADO, false, "30.00", "2.00");
        Agendamento concluidoPago = agendamento(StatusAgendamento.CONCLUIDO, true, "40.00", "3.00");
        Agendamento concluidoEmAberto = agendamento(StatusAgendamento.CONCLUIDO, false, "50.00", "4.00");
        Agendamento canceladoPago = agendamento(StatusAgendamento.CANCELADO, true, "60.00", "5.00");

        FinanceiroService.Resumo resumo = service.resumir(List.of(
                pendentePago, confirmado, concluidoPago, concluidoEmAberto, canceladoPago));

        assertEquals(new BigDecimal("50.00"), resumo.previsto());
        assertEquals(new BigDecimal("90.00"), resumo.realizado());
        assertEquals(new BigDecimal("60.00"), resumo.pago());
        assertEquals(new BigDecimal("50.00"), resumo.aReceber());
        assertEquals(new BigDecimal("3.00"), resumo.taxasPagas());
    }

    private Agendamento agendamento(StatusAgendamento status, boolean pago, String liquido, String taxa) {
        Agendamento agendamento = new Agendamento();
        agendamento.setStatus(status);
        agendamento.setPago(pago);
        agendamento.setValorLiquido(new BigDecimal(liquido));
        agendamento.setTaxa(new BigDecimal(taxa));
        return agendamento;
    }
}

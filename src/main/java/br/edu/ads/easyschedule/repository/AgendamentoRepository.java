package br.edu.ads.easyschedule.repository;
import br.edu.ads.easyschedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AgendamentoRepository extends JpaRepository<Agendamento,Long> {
 long countByClienteIdAndStatus(Long clienteId, StatusAgendamento status);
 java.util.List<Agendamento> findAllByClienteIdOrderByDataDescInicioDesc(Long clienteId);
 java.util.List<Agendamento> findAllByProfissionalIdOrderByDataDescInicioDesc(Long profissionalId);
 @Query("select count(a) from Agendamento a where a.data = :data and a.status <> br.edu.ads.easyschedule.model.StatusAgendamento.CANCELADO and (a.profissional.id = :profissional or a.cliente.id = :cliente) and a.inicio < :fim and a.fim > :inicio")
 long conflitos(@Param("data") java.time.LocalDate data, @Param("inicio") java.time.LocalTime inicio, @Param("fim") java.time.LocalTime fim, @Param("profissional") Long profissional, @Param("cliente") Long cliente);
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @Query("select a from Agendamento a where a.id = :id")
 java.util.Optional<Agendamento> lockById(@Param("id") Long id);
 java.util.List<Agendamento> findAllByOrderByDataDescInicioDesc();
}

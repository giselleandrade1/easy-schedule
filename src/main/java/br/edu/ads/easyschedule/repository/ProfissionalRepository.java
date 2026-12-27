package br.edu.ads.easyschedule.repository;
import br.edu.ads.easyschedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
public interface ProfissionalRepository extends JpaRepository<Profissional,Long> {
 boolean existsByEmailIgnoreCase(String email);
 @EntityGraph(attributePaths={"servicos","disponibilidades"})
 java.util.Optional<Profissional> findByEmailIgnoreCase(String email);
 @EntityGraph(attributePaths={"servicos","disponibilidades"})
 @Query("select distinct p from Profissional p")
 java.util.List<Profissional> findAllWithServicosAndDisponibilidades();
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from Profissional e where e.id = :id")
 java.util.Optional<Profissional> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}

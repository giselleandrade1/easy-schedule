package br.edu.ads.easyschedule.repository;
import br.edu.ads.easyschedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
public interface ClienteRepository extends JpaRepository<Cliente,Long> {
 boolean existsByEmailIgnoreCase(String email);
 java.util.Optional<Cliente> findByEmailIgnoreCase(String email);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from Cliente e where e.id = :id")
 java.util.Optional<Cliente> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}

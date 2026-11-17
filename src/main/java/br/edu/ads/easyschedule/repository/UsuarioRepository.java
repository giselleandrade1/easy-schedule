package br.edu.ads.easyschedule.repository;
import br.edu.ads.easyschedule.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UsuarioRepository extends JpaRepository<Usuario,Long> {
 boolean existsByEmailIgnoreCase(String email);
 java.util.Optional<Usuario> findByEmailIgnoreCase(String email);
}

package bi.gov.titres.repository;

import bi.gov.titres.entity.ParametreSysteme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParametreSystemeRepository extends JpaRepository<ParametreSysteme, Long> {
    Optional<ParametreSysteme> findByCle(String cle);

    List<ParametreSysteme> findAllByOrderByGroupeAscIdAsc();
}

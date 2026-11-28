package bi.gov.titres.repository;

import bi.gov.titres.entity.Province;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProvinceRepository extends JpaRepository<Province, Long> {
    List<Province> findAllByOrderByNomAsc();

    boolean existsByCode(String code);
}

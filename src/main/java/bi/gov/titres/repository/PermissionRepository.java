package bi.gov.titres.repository;

import bi.gov.titres.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {
    List<Permission> findAllByOrderByModuleAscLibelleAsc();
}

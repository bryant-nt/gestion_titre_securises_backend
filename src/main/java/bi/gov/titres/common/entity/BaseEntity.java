package bi.gov.titres.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** Champs de traçabilité communs : qui a créé / modifié et quand. */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @CreatedDate
    @Column(name = "cree_le", nullable = false, updatable = false)
    private LocalDateTime creeLe;

    @LastModifiedDate
    @Column(name = "modifie_le")
    private LocalDateTime modifieLe;

    @CreatedBy
    @Column(name = "cree_par", updatable = false, length = 60)
    private String creePar;

    @LastModifiedBy
    @Column(name = "modifie_par", length = 60)
    private String modifiePar;
}

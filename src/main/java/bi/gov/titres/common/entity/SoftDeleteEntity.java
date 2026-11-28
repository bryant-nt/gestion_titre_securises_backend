package bi.gov.titres.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Entité supprimable logiquement (envoyée à la corbeille avec un motif). */
@Getter
@Setter
@MappedSuperclass
public abstract class SoftDeleteEntity extends BaseEntity {

    @Column(name = "supprime", nullable = false)
    private boolean supprime = false;

    @Column(name = "supprime_le")
    private LocalDateTime supprimeLe;

    @Column(name = "supprime_par", length = 60)
    private String supprimePar;

    @Column(name = "motif_suppression", length = 500)
    private String motifSuppression;

    public void marquerSupprime(String par, String motif) {
        this.supprime = true;
        this.supprimeLe = LocalDateTime.now();
        this.supprimePar = par;
        this.motifSuppression = motif;
    }

    public void restaurer() {
        this.supprime = false;
        this.supprimeLe = null;
        this.supprimePar = null;
        this.motifSuppression = null;
    }
}

package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Dépôt (salle d'archives). Contient des étagères. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_depot")
public class ArchiveDepot extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String libelle;

    /** Bâtiment, étage, porte... */
    @Column(length = 200)
    private String localisation;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean actif = true;
}

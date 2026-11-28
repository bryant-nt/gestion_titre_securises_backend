package bi.gov.titres.entity;

import bi.gov.titres.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Boîte d'archives posée sur un niveau d'une étagère ; contient des dossiers rangés par position. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "archive_boite")
public class ArchiveBoite extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etagere_id")
    private ArchiveEtagere etagere;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    /** Niveau (tablette) de l'étagère, 1 = en haut. */
    @Column(nullable = false)
    private int niveau = 1;

    /** Ordre de la boîte sur le niveau, de gauche à droite. */
    @Column(nullable = false)
    private int rang = 1;

    /** Nombre maximum de dossiers. */
    @Column(nullable = false)
    private int capacite = 50;

    @Column(length = 120)
    private String libelle;

    @Column(nullable = false)
    private boolean actif = true;
}

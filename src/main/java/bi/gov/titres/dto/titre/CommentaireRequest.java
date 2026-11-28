package bi.gov.titres.dto.titre;

import jakarta.validation.constraints.Size;

public record CommentaireRequest(@Size(max = 1000) String commentaire) {
}

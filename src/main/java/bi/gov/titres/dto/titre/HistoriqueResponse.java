package bi.gov.titres.dto.titre;

import bi.gov.titres.dto.admin.JournalAuditResponse;

import java.util.List;

public record HistoriqueResponse(List<JournalAuditResponse> audit, List<ImpressionResponse> impressions,
                                 List<DemandeReimpressionResponse> demandes) {
}

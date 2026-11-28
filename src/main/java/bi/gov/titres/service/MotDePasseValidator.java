package bi.gov.titres.service;

import bi.gov.titres.exception.BusinessException;

/** Politique de mot de passe : 8 caractères min., majuscule, minuscule, chiffre, caractère spécial. */
public final class MotDePasseValidator {

    private MotDePasseValidator() {
    }

    public static void valider(String mdp) {
        if (mdp == null || mdp.length() < 8
                || !mdp.matches(".*[A-Z].*") || !mdp.matches(".*[a-z].*")
                || !mdp.matches(".*\\d.*") || !mdp.matches(".*[^A-Za-z0-9].*")) {
            throw new BusinessException("Le mot de passe doit contenir au moins 8 caractères, une majuscule, "
                    + "une minuscule, un chiffre et un caractère spécial");
        }
    }
}

package bi.gov.titres.pdf;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.util.Matrix;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Génère le titre foncier au format A4 (recto + verso), mise en page sobre et structurée :
 * en-tête institutionnel, tableau d'identification, texte d'inscription au livre foncier,
 * croquis avec tableau des bornes, bloc de délivrance et de signature ; verso pour les charges
 * et annotations. Seul le QR code de vérification est imprimé : filigranes et autres sécurités sont sur le papier.
 */
public final class TitrePdfGenerator {

    // ---- Grille A4 (mm, depuis le haut à gauche)
    private static final double G = 18, D = 192, L = D - G;         // marges et largeur utile (174 mm)
    private static final double CENTRE = (G + D) / 2;
    private static final double BAS_CONTENU = 282;                   // au-dessus du pied de page
    private static final double HAUT_SIGNATURE = 249;                // début du bloc de délivrance
    private static final double LARGEUR_TABLE_BORNES = 54;
    private static final float GRIS_FOND = 0.93f, GRIS_TEXTE = 0.38f;

    private final PdfOutils o = new PdfOutils();

    public byte[] generer(TitreDocument t) throws IOException {
        return generer(List.of(t));
    }

    /**
     * Plusieurs exemplaires dans un même PDF, chacun en recto-verso, dans l'ordre donné
     * (ORIGINAL puis DUPLICATA) : une seule impression sort les deux titres.
     */
    public byte[] generer(List<TitreDocument> exemplaires) throws IOException {
        if (exemplaires.isEmpty()) throw new IllegalArgumentException("Aucun exemplaire à générer");
        TitreDocument t = exemplaires.get(0);
        try (PDDocument doc = new PDDocument()) {
            PDRectangle format = new PDRectangle(o.mm(t.papierLargeurMm()), o.mm(t.papierHauteurMm()));
            PDImageXObject imageCroquis = t.croquisImage() == null || t.croquisImage().length == 0 ? null
                    : PDImageXObject.createFromByteArray(doc, t.croquisImage(), "croquis");
            PDImageXObject armoiries = t.logos() ? logo(doc, "armoiries.png") : null;
            PDImageXObject dtfcn = t.logos() ? logo(doc, "dtfcn.png") : null;
            for (TitreDocument e : exemplaires) {
                PDPage recto = new PDPage(format);
                PDPage verso = new PDPage(format);
                doc.addPage(recto);
                doc.addPage(verso);
                boolean bornesAuVerso;
                try (PDPageContentStream cs = new PDPageContentStream(doc, recto)) {
                    calage(cs, e);
                    bornesAuVerso = dessinerRecto(cs, e, imageCroquis, armoiries, dtfcn);
                }
                try (PDPageContentStream cs = new PDPageContentStream(doc, verso)) {
                    calage(cs, e);
                    dessinerVerso(cs, e, bornesAuVerso);
                }
            }

            PDDocumentInformation info = doc.getDocumentInformation();
            info.setTitle("Titre foncier " + t.numeroDossier() + (t.apercu() ? " (aperçu)" : "")
                    + (exemplaires.size() > 1 ? " – original et duplicata" : ""));
            info.setAuthor(t.institution());
            info.setCreationDate(Calendar.getInstance());

            // Le PDF ne peut pas être modifié ; l'aperçu ne peut pas être imprimé
            AccessPermission perm = new AccessPermission();
            perm.setCanModify(false);
            perm.setCanModifyAnnotations(false);
            perm.setCanFillInForm(false);
            perm.setCanAssembleDocument(false);
            perm.setCanPrint(!t.apercu());
            perm.setCanPrintFaithful(!t.apercu());
            StandardProtectionPolicy policy = new StandardProtectionPolicy(UUID.randomUUID().toString(), "", perm);
            policy.setEncryptionKeyLength(128);
            doc.protect(policy);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    /** Mise à l'échelle si le papier n'est pas exactement A4 + calage de l'imprimante. */
    private void calage(PDPageContentStream cs, TitreDocument t) throws IOException {
        double s = Math.min(t.papierLargeurMm() / PdfOutils.PAGE_L, t.papierHauteurMm() / PdfOutils.PAGE_H);
        double tx = (t.papierLargeurMm() - PdfOutils.PAGE_L * s) / 2 + t.decalageXMm();
        double ty = (t.papierHauteurMm() - PdfOutils.PAGE_H * s) / 2 - t.decalageYMm();
        cs.transform(new Matrix((float) s, 0, 0, (float) s, o.mm(tx), o.mm(ty)));
    }

    // =====================================================================
    //  RECTO
    // =====================================================================
    /** @return true si le tableau des bornes est trop long et doit aller au verso */
    private boolean dessinerRecto(PDPageContentStream cs, TitreDocument t, PDImageXObject imageCroquis,
                                  PDImageXObject armoiries, PDImageXObject dtfcn) throws IOException {
        noir(cs);
        double y = entete(cs, t);
        // Armoiries de la République à gauche, logo de la DTFCN à droite, à hauteur du bloc République / Ministère
        if (armoiries != null) image(cs, armoiries, G, 9, 24);
        if (dtfcn != null) image(cs, dtfcn, D - 23, 9.5, 23);
        y = blocLivreFoncier(cs, t, y + 4);

        // Texte d'inscription : taille adaptée pour laisser au moins 60 mm au croquis
        float taille = 11f;
        double interligne = 4.9;
        double hauteur = 0;
        for (float essai : new float[]{11.5f, 11f, 10.5f, 10f, 9.5f}) {
            taille = essai;
            interligne = essai * 0.445;
            hauteur = hauteurTexte(tousParagraphes(t), taille, interligne);
            double finTexte = y + 4 + 8.2 + 1.5 + essai * 0.445 * 0.75 + hauteur;
            if (finTexte + 2 + 8.2 + 64 + 6 <= HAUT_SIGNATURE - 2) break;
        }

        y = y + 5;   // pas de bandeau : le texte suit directement le bloc Livre Foncier
        double hautCroquis = y + 1.5 + interligne * 0.75 + hauteur + 2;
        double hauteurCroquis = Math.max(48, Math.min(100, HAUT_SIGNATURE - 2 - 6 - 8.2 - 1 - hautCroquis));
        double largeurCroquis = L - LARGEUR_TABLE_BORNES - 4;

        ecrireParagraphes(cs, tousParagraphes(t), G, L, y + 1.5, taille, interligne);

        // Croquis (image choisie par l'utilisateur) + tableau des bornes
        double yc = hautCroquis + 2;   // pas de bandeau au-dessus du croquis
        double[] cadre = imageCroquis(cs, imageCroquis, G, yc + 1, largeurCroquis, hauteurCroquis);
        noir(cs);
        if (t.echelle() != null) {
            o.ecrire(cs, "Échelle 1/" + t.echelle(), o.helvetica(), 7.5f, cadre[0] + 2.5, yc + 1 + cadre[1] - 2.5);
        }
        boolean auVerso = !tableauBornes(cs, t.bornes(), D - LARGEUR_TABLE_BORNES, yc + 1, LARGEUR_TABLE_BORNES, hauteurCroquis);
        double basCroquis = Math.max(cadre[1], auVerso ? hauteurCroquis : 6 + t.bornes().size() * 4.3);

        // Mention des charges, sous le croquis
        o.ecrire(cs, t.mentionCharges(), o.helveticaItalique(), 8.5f, G, yc + 1 + basCroquis + 4.2);

        // Bloc bas : QR code de vérification à gauche, délivrance et signature à droite
        double ys = HAUT_SIGNATURE;
        blocQr(cs, t, G, ys);
        double cx = 151;
        String[] fait = t.faitA().split("\\|");
        o.ecrireCentre(cs, fait[0], o.helvetica(), 9.5f, cx, ys + 3);
        if (fait.length > 1) o.ecrireCentre(cs, fait[1].trim(), o.helvetica(), 9.5f, cx, ys + 7.5);
        o.ecrireCentre(cs, t.conservateurTitre(), o.helveticaGras(), 10f, cx, ys + 14);
        gris(cs);
        o.ecrireCentre(cs, "Signature et sceau", o.helveticaItalique(), 7f, cx, ys + 23);
        noir(cs);
        o.ecrireCentre(cs, t.conservateurNom(), o.timesGras(), 11f, cx, ys + 33);

        piedDePage(cs, t, "Recto");
        return auVerso;
    }

    /** En-tête institutionnel ; renvoie la position Y sous l'en-tête. */
    /** Logo fourni avec le logiciel (src/main/resources/logos) ; null s'il est absent. */
    private static PDImageXObject logo(PDDocument doc, String nom) {
        try (var in = TitrePdfGenerator.class.getResourceAsStream("/logos/" + nom)) {
            return in == null ? null : PDImageXObject.createFromByteArray(doc, in.readAllBytes(), nom);
        } catch (IOException e) {
            return null;
        }
    }

    /** Image posée en (x, y) mm depuis le coin haut gauche, hauteur h mm, proportions conservées. */
    private void image(PDPageContentStream cs, PDImageXObject img, double x, double y, double h) throws IOException {
        double l = h * img.getWidth() / img.getHeight();
        cs.drawImage(img, o.x(x), o.y(y + h), o.mm(l), o.mm(h));
    }

    private double entete(PDPageContentStream cs, TitreDocument t) throws IOException {
        o.ecrireCentre(cs, espacer(t.republique().toUpperCase()), o.helveticaGras(), 12.5f, CENTRE, 18);
        o.ecrireCentre(cs, t.ministere(), o.helvetica(), 9f, CENTRE, 23.5);
        o.ecrireCentre(cs, t.institution(), o.helvetica(), 9f, CENTRE, 27.8);
        cs.setLineWidth(o.mm(0.6));
        o.ligne(cs, CENTRE - 22, 31, CENTRE + 22, 31, 0.6);

        o.ecrireCentre(cs, espacer("TITRE FONCIER"), o.timesGras(), 23f, CENTRE, 42);
        // Mention DUPLICATA / ORIGINAL dans un cadre
        String mention = espacer(t.mentionType());
        double l = o.largeurMm(mention, o.helveticaGras(), 10f) + 10;
        cs.setLineWidth(o.mm(0.35));
        cs.addRect(o.x(CENTRE - l / 2), o.y(52), o.mm(l), o.mm(6.5));
        cs.stroke();
        o.ecrireCentre(cs, mention, o.helveticaGras(), 10f, CENTRE, 50.1);
        return 52;
    }

    /**
     * Bloc « Livre Foncier » comme sur les titres existants :
     * « Livre Foncier » à gauche, « Commune de » soulignée + nom de la commune à droite,
     * puis la ligne « Vol. …   folio … ».
     */
    private double blocLivreFoncier(PDPageContentStream cs, TitreDocument t, double y) throws IOException {
        noir(cs);
        o.ecrire(cs, "Livre Foncier", o.helveticaGras(), 12f, G, y + 7);

        double cx = 162;
        o.ecrireCentre(cs, "Commune de", o.helveticaGras(), 11f, cx, y + 6);
        o.ligne(cs, cx - 26, y + 7.6, cx + 26, y + 7.6, 0.35);
        o.ecrireCentre(cs, t.commune().toUpperCase(), o.timesGras(), 12f, cx, y + 13.5);

        o.ecrire(cs, "Vol.", o.helveticaGras(), 11f, G, y + 21);
        o.ecrire(cs, t.volume(), o.timesGras(), 12f, G + 9, y + 21);
        o.ecrire(cs, "folio", o.helveticaGras(), 11f, 100, y + 21);
        o.ecrire(cs, t.folio(), o.timesGras(), 12f, 111, y + 21);
        return y + 24;
    }

    /** Bandeau de section : fond gris clair, filet foncé à gauche, titre en capitales. */
    /** Intertitre sobre (verso) : texte centré en gras, souligné, sans bandeau grisé. */
    private double titreSection(PDPageContentStream cs, String titre, double y) throws IOException {
        noir(cs);
        double l = o.largeurMm(titre, o.timesGras(), 11.5f);
        o.ecrireCentre(cs, titre, o.timesGras(), 11.5f, CENTRE, y + 4.6);
        o.ligne(cs, CENTRE - l / 2, y + 5.6, CENTRE + l / 2, y + 5.6, 0.3);
        return y + 6.2 + 2;
    }

    /** Tableau des coordonnées des bornes ; renvoie false s'il ne tient pas dans la hauteur donnée. */
    private boolean tableauBornes(PDPageContentStream cs, List<TitreDocument.Borne> bornes, double x, double y,
                                  double largeur, double hauteurMax) throws IOException {
        double hl = 4.3;
        int places = (int) Math.floor((hauteurMax - 6) / hl);
        if (bornes.size() > places) {
            cs.setLineWidth(o.mm(0.3));
            cs.addRect(o.x(x), o.y(y + hauteurMax), o.mm(largeur), o.mm(hauteurMax));
            cs.stroke();
            gris(cs);
            o.ecrireCentre(cs, "Coordonnées des bornes", o.helveticaGras(), 8f, x + largeur / 2, y + hauteurMax / 2 - 2);
            o.ecrireCentre(cs, "(voir au verso)", o.helvetica(), 8f, x + largeur / 2, y + hauteurMax / 2 + 2.5);
            noir(cs);
            return false;
        }
        tableBornes(cs, bornes, x, y, largeur, hl);
        return true;
    }

    private void tableBornes(PDPageContentStream cs, List<TitreDocument.Borne> bornes, double x, double y, double largeur, double hl)
            throws IOException {
        double c1 = 9, c2 = (largeur - c1) / 2;
        cs.setNonStrokingColor(GRIS_FOND, GRIS_FOND, GRIS_FOND);
        cs.addRect(o.x(x), o.y(y + 6), o.mm(largeur), o.mm(6));
        cs.fill();
        noir(cs);
        o.ecrireCentre(cs, "Borne", o.helveticaGras(), 7f, x + c1 / 2, y + 4);
        o.ecrireCentre(cs, "X (m)", o.helveticaGras(), 7f, x + c1 + c2 / 2, y + 4);
        o.ecrireCentre(cs, "Y (m)", o.helveticaGras(), 7f, x + c1 + c2 + c2 / 2, y + 4);
        double yy = y + 6;
        for (TitreDocument.Borne b : bornes) {
            o.ecrireCentre(cs, b.numero(), o.helvetica(), 7.5f, x + c1 / 2, yy + 3.1);
            o.ecrireCentre(cs, b.x(), o.helvetica(), 7.5f, x + c1 + c2 / 2, yy + 3.1);
            o.ecrireCentre(cs, b.y(), o.helvetica(), 7.5f, x + c1 + c2 + c2 / 2, yy + 3.1);
            yy += hl;
        }
        cs.setLineWidth(o.mm(0.25));
        cs.setStrokingColor(0.55f, 0.55f, 0.55f);
        cs.addRect(o.x(x), o.y(yy), o.mm(largeur), o.mm(yy - y));
        cs.stroke();
        for (double yl = y + 6; yl < yy - 0.1; yl += hl) o.ligne(cs, x, yl, x + largeur, yl, 0.15);
        o.ligne(cs, x + c1, y, x + c1, yy, 0.15);
        o.ligne(cs, x + c1 + c2, y, x + c1 + c2, yy, 0.15);
        cs.setStrokingColor(0f, 0f, 0f);
    }

    /** QR code de vérification + numéro de série et code (zone réservée dans l'aperçu). */
    private void blocQr(PDPageContentStream cs, TitreDocument t, double x, double y) throws IOException {
        double taille = 26;
        if (t.apercu() || t.codeVerification() == null) {
            cs.setStrokingColor(0.6f, 0.6f, 0.6f);
            cs.setLineDashPattern(new float[]{3, 2}, 0);
            cs.setLineWidth(o.mm(0.3));
            cs.addRect(o.x(x), o.y(y + taille), o.mm(taille), o.mm(taille));
            cs.stroke();
            cs.setLineDashPattern(new float[]{}, 0);
            gris(cs);
            o.ecrireCentre(cs, "QR code", o.helveticaGras(), 7.5f, x + taille / 2, y + taille / 2 - 1);
            o.ecrireCentre(cs, "attribué à l'impression", o.helvetica(), 6.5f, x + taille / 2, y + taille / 2 + 3);
        } else {
            String contenu = (t.urlVerification() == null ? "" : t.urlVerification()) + t.codeVerification();
            try {
                BitMatrix m = new QRCodeWriter().encode(contenu, BarcodeFormat.QR_CODE, 0, 0,
                        Map.of(EncodeHintType.MARGIN, 0, EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M));
                double module = taille / m.getWidth();
                noir(cs);
                for (int i = 0; i < m.getWidth(); i++) {
                    for (int j = 0; j < m.getHeight(); j++) {
                        if (m.get(i, j)) cs.addRect(o.x(x + i * module), o.y(y + (j + 1) * module), o.mm(module) + 0.05f, o.mm(module) + 0.05f);
                    }
                }
                cs.fill();
            } catch (WriterException e) {
                throw new IOException("QR code impossible : " + e.getMessage(), e);
            }
        }
        double xt = x + taille + 3.5;
        noir(cs);
        o.ecrire(cs, "Vérification du titre", o.helveticaGras(), 8f, xt, y + 5);
        gris(cs);
        o.ecrire(cs, "Scannez le QR code ou saisissez", o.helvetica(), 7f, xt, y + 9.5);
        o.ecrire(cs, "le code sur le site de vérification.", o.helvetica(), 7f, xt, y + 13);
        noir(cs);
        o.ecrire(cs, "N° de série : " + (t.numeroSerie() == null ? "—" : t.numeroSerie()), o.helvetica(), 7.5f, xt, y + 19);
        o.ecrire(cs, "Code : " + (t.codeVerification() == null ? "—" : t.codeVerification()), o.helveticaGras(), 7.5f, xt, y + 23.5);
    }

    // =====================================================================
    //  VERSO
    // =====================================================================
    private void dessinerVerso(PDPageContentStream cs, TitreDocument t, boolean bornesAuVerso) throws IOException {
        noir(cs);
        // Rappel de l'identification du titre
        String rappel = "TITRE FONCIER  –  Volume " + t.volume() + ", folio " + t.folio() + "  –  Commune de " + t.commune().toUpperCase()
                + (t.numeroCadastral() == null || t.numeroCadastral().isBlank() ? "" : "  –  N° cadastral " + t.numeroCadastral());
        o.ecrireCentre(cs, rappel, o.helveticaGras(), 9f, CENTRE, 18);
        o.ligne(cs, G, 21, D, 21, 0.4);

        double y = titreSection(cs, t.versoTitre(), 26);
        float taille = 11f;
        double il = 4.9;
        if (t.annotationTexte() != null && !t.annotationTexte().isBlank()) {
            y += 3;
            o.ecrire(cs, "Annotation du titre foncier électronique sécurisé", o.timesGras(), 11f, G, y + 1);
            y = ecrireParagraphes(cs, List.of(t.annotationTexte()), G, L, y + 6.5, taille, il);
            String[] fait = t.faitA().split("\\|");
            double cx = 151;
            o.ecrireCentre(cs, fait[0], o.helvetica(), 9.5f, cx, y + 3);
            if (fait.length > 1) o.ecrireCentre(cs, fait[1].trim(), o.helvetica(), 9.5f, cx, y + 7.5);
            o.ecrireCentre(cs, t.conservateurTitre(), o.helveticaGras(), 10f, cx, y + 13.5);
            o.ecrireCentre(cs, t.conservateurNom(), o.timesGras(), 11f, cx, y + 31);
            y += 36;
        }
        if (t.annotationsSupplementaires() != null) {
            for (String a : t.annotationsSupplementaires()) {
                if (a == null || a.isBlank()) continue;
                y = ecrireParagraphes(cs, List.of(a), G, L, y + 4, taille, il);
            }
        }
        if (bornesAuVerso) {
            y = titreSection(cs, "Coordonnées des bornes", y + 4);
            int parColonne = (int) Math.ceil(t.bornes().size() / 3.0);
            double lc = (L - 8) / 3;
            for (int c = 0; c < 3; c++) {
                List<TitreDocument.Borne> part = t.bornes().subList(Math.min(c * parColonne, t.bornes().size()),
                        Math.min((c + 1) * parColonne, t.bornes().size()));
                if (!part.isEmpty()) tableBornes(cs, part, G + c * (lc + 4), y, lc, 4.3);
            }
            y += 6 + parColonne * 4.3 + 2;
        }

        // Zone réservée aux annotations ultérieures
        double haut = y + 8;
        if (BAS_CONTENU - haut > 30) {
            gris(cs);
            o.ecrire(cs, "Annotations ultérieures", o.helveticaItalique(), 8f, G, haut);
            cs.setStrokingColor(0.8f, 0.8f, 0.8f);
            for (double yl = haut + 9; yl < BAS_CONTENU - 2; yl += 9) o.ligne(cs, G, yl, D, yl, 0.2);
            cs.setStrokingColor(0f, 0f, 0f);
            noir(cs);
        }
        piedDePage(cs, t, "Verso");
    }

    // =====================================================================
    //  Outils de mise en page
    // =====================================================================
    private void piedDePage(PDPageContentStream cs, TitreDocument t, String face) throws IOException {
        cs.setStrokingColor(0.6f, 0.6f, 0.6f);
        o.ligne(cs, G, 285, D, 285, 0.25);
        cs.setStrokingColor(0f, 0f, 0f);
        gris(cs);
        String gauche = t.mentionType() + (t.destination() == null ? "" : " – " + t.destination()) + "  –  dossier " + t.numeroDossier();
        o.ecrire(cs, gauche, o.helveticaGras(), 7f, G, 289);
        String droite = (t.apercu() ? "APERÇU" : "N° de série " + (t.numeroSerie() == null ? "—" : t.numeroSerie())) + "  –  " + face;
        o.ecrire(cs, droite, o.helvetica(), 7f, D - o.largeurMm(droite, o.helvetica(), 7f), 289);
        noir(cs);
    }

    private List<String> tousParagraphes(TitreDocument t) {
        List<String> tous = new ArrayList<>(t.paragraphes());
        tous.add(t.mentionCroquis());
        return tous;
    }

    /**
     * Cadre du croquis ajusté à l'image : quelle que soit sa taille, l'image est agrandie ou réduite
     * (proportions conservées) pour occuper au mieux la zone l × h, et le cadre épouse ses dimensions.
     * Renvoie {x du cadre, hauteur du cadre}.
     */
    private double[] imageCroquis(PDPageContentStream cs, PDImageXObject img, double x, double y, double l, double h) throws IOException {
        noir(cs);
        cs.setLineWidth(o.mm(0.3));
        if (img == null) {
            cs.addRect(o.x(x), o.y(y + h), o.mm(l), o.mm(h));
            cs.stroke();
            gris(cs);
            o.ecrireCentre(cs, "Image du croquis non fournie", o.helveticaItalique(), 9f, x + l / 2, y + h / 2);
            noir(cs);
            return new double[]{x, h};
        }
        double marge = 1.2;
        double k = Math.min((l - 2 * marge) / img.getWidth(), (h - 2 * marge) / img.getHeight());
        double li = img.getWidth() * k, hi = img.getHeight() * k;
        double lc = li + 2 * marge, hc = hi + 2 * marge;
        double xc = x + (l - lc) / 2;           // centré dans la colonne du croquis
        cs.drawImage(img, o.x(xc + marge), o.y(y + marge + hi), o.mm(li), o.mm(hi));
        cs.addRect(o.x(xc), o.y(y + hc), o.mm(lc), o.mm(hc));
        cs.stroke();
        return new double[]{xc, hc};
    }

    // ---- Style « machine à écrire » des titres existants : Courier gras, aligné à gauche, sans retrait,
    //      une ligne vide entre paragraphes et un trait qui ferme chaque paragraphe jusqu'à la marge.
    private double hauteurTexte(List<String> paragraphes, float taille, double interligne) {
        double h = 0;
        for (String p : paragraphes) {
            h += Math.max(1, lignesEquilibrees(p, o.timesRoman(), taille, L, 0).size()) * interligne + interligne * 0.85;
        }
        return h;
    }

    /**
     * Découpe en évitant les mots orphelins : si la dernière ligne n'a qu'un ou deux mots,
     * on y fait descendre les derniers mots de la ligne précédente (qui reste justifiée).
     */
    private List<String> lignesEquilibrees(String p, PDFont f, float taille, double largeur, double retrait) {
        List<String> lignes = new ArrayList<>(o.decouper(p, f, taille, largeur, retrait));
        int n = lignes.size();
        if (n < 2) return lignes;
        for (int essai = 0; essai < 1 && orpheline(lignes.get(n - 1), f, taille, largeur); essai++) {
            String avant = lignes.get(n - 2);
            int k = avant.lastIndexOf(' ');
            if (k <= 0 || avant.substring(0, k).trim().split(" +").length < 5) break;
            String nouvelle = avant.substring(k + 1) + " " + lignes.get(n - 1);
            if (o.largeurMm(nouvelle, f, taille) > largeur) break;
            lignes.set(n - 2, avant.substring(0, k));
            lignes.set(n - 1, nouvelle);
        }
        return lignes;
    }

    private boolean orpheline(String ligne, PDFont f, float taille, double largeur) {
        return ligne.trim().split(" +").length < 2 || o.largeurMm(ligne, f, taille) < largeur * 0.12;
    }

    /** Paragraphes au style des titres existants (police Times). Renvoie le Y final. */
    private double ecrireParagraphes(PDPageContentStream cs, List<String> paragraphes, double x, double largeur, double y,
                                     float taille, double interligne) throws IOException {
        PDFont f = o.timesRoman();
        y += interligne * 0.75;
        for (String p : paragraphes) {
            List<String> lignes = lignesEquilibrees(p, f, taille, largeur, 0);
            for (int i = 0; i < lignes.size(); i++) {
                o.ecrire(cs, lignes.get(i), f, taille, x, y);
                if (i == lignes.size() - 1) {
                    // trait de fermeture du paragraphe, jusqu'à la marge droite
                    double debut = x + o.largeurMm(lignes.get(i), f, taille) + 2;
                    if (x + largeur - debut > 6) o.ligne(cs, debut, y - taille * 0.1, x + largeur, y - taille * 0.1, 0.4);
                }
                y += interligne;
            }
            y += interligne * 0.85;
        }
        return y;
    }

    private String tronquer(String s, PDFont f, float taille, double largeur) {
        if (s == null) return "";
        if (o.largeurMm(s, f, taille) <= largeur) return s;
        String r = s;
        while (r.length() > 1 && o.largeurMm(r + "…", f, taille) > largeur) r = r.substring(0, r.length() - 1);
        return r + "…";
    }

    private static String espacer(String s) {
        return String.join(" ", s.split("")).replace("   ", "  ");
    }

    private static String vide(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    private void noir(PDPageContentStream cs) throws IOException {
        cs.setNonStrokingColor(0f, 0f, 0f);
        cs.setStrokingColor(0f, 0f, 0f);
    }

    private void gris(PDPageContentStream cs) throws IOException {
        cs.setNonStrokingColor(GRIS_TEXTE, GRIS_TEXTE, GRIS_TEXTE);
    }
}

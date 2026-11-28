package bi.gov.titres.service;

import bi.gov.titres.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

/**
 * Stockage des images de croquis sur le disque, dans le dossier du backend « images-croquis »
 * (propriété app.croquis.dossier, créé automatiquement). L'image n'est PAS enregistrée dans la base :
 * la base garde seulement son lien relatif, par exemple « images-croquis/2026/11/3f9a….png ».
 * Toute image reçue (JPEG, PNG, TIFF ou 1re page d'un PDF) est convertie en PNG sur fond blanc.
 */
@Slf4j
@Component
public class CroquisImageStockage {

    private static final int COTE_MAX = 2400;
    private static final long TAILLE_MAX = 20L * 1024 * 1024;

    @Value("${app.croquis.dossier:./images-croquis}")
    private String dossier;

    /** Ancien emplacement (versions précédentes), lu seulement si l'image n'est pas trouvée. */
    @Value("${app.stockage.dossier:./stockage-documents}")
    private String ancienDossier;

    /** Convertit le fichier reçu en PNG, l'enregistre et renvoie le lien à mettre en base. */
    public String enregistrer(byte[] contenu, String nomOriginal) {
        if (contenu == null || contenu.length == 0) throw new BusinessException("Fichier vide");
        if (contenu.length > TAILLE_MAX) throw new BusinessException("Image trop volumineuse (20 Mo maximum)");
        String ext = nomOriginal != null && nomOriginal.contains(".")
                ? nomOriginal.substring(nomOriginal.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        try {
            BufferedImage img;
            if ("pdf".equals(ext) || (contenu.length > 4 && contenu[0] == '%' && contenu[1] == 'P' && contenu[2] == 'D' && contenu[3] == 'F')) {
                try (PDDocument pdf = PDDocument.load(contenu)) {
                    if (pdf.getNumberOfPages() == 0) throw new BusinessException("PDF sans page");
                    img = new PDFRenderer(pdf).renderImageWithDPI(0, 200, ImageType.RGB);
                }
            } else {
                img = ImageIO.read(new ByteArrayInputStream(contenu));
            }
            if (img == null) throw new BusinessException("Format non accepté. Formats autorisés : JPEG, PNG, TIFF, PDF");
            img = normaliser(img);
            LocalDate j = LocalDate.now();
            String relatif = String.format("%d/%02d/%s.png", j.getYear(), j.getMonthValue(), UUID.randomUUID());
            Path cible = resoudre(relatif);
            Files.createDirectories(cible.getParent());
            ImageIO.write(img, "png", cible.toFile());
            return racine().getFileName() + "/" + relatif;
        } catch (IOException e) {
            throw new BusinessException("Lecture de l'image impossible : " + e.getMessage());
        }
    }

    public byte[] lire(String lien) {
        if (lien == null) return null;
        try {
            Path p = resoudre(relatif(lien));
            if (!Files.exists(p)) {
                Path ancien = Paths.get(ancienDossier, "croquis", Paths.get(lien).getFileName().toString());
                if (Files.exists(ancien)) p = ancien;
            }
            return Files.readAllBytes(p);
        } catch (IOException | RuntimeException e) {
            log.warn("Image de croquis {} introuvable", lien);
            return null;
        }
    }

    public void supprimer(String lien) {
        if (lien == null) return;
        try {
            Files.deleteIfExists(resoudre(relatif(lien)));
        } catch (IOException | RuntimeException e) {
            log.warn("Suppression de l'image de croquis {} impossible", lien);
        }
    }

    private Path racine() {
        return Paths.get(dossier).toAbsolutePath().normalize();
    }

    /** « images-croquis/2026/11/x.png » → « 2026/11/x.png » (le lien commence par le nom du dossier). */
    private String relatif(String lien) {
        String l = lien.replace('\\', '/');
        String prefixe = racine().getFileName() + "/";
        return l.startsWith(prefixe) ? l.substring(prefixe.length()) : l;
    }

    private Path resoudre(String relatif) {
        Path r = racine();
        Path p = r.resolve(relatif).normalize();
        if (!p.startsWith(r)) throw new BusinessException("Lien d'image invalide");
        return p;
    }
    /** Fond blanc (transparence), couleurs RVB, réduction si l'image est très grande. */
    private static BufferedImage normaliser(BufferedImage src) {
        double k = Math.min(1.0, (double) COTE_MAX / Math.max(src.getWidth(), src.getHeight()));
        int l = Math.max(1, (int) Math.round(src.getWidth() * k));
        int h = Math.max(1, (int) Math.round(src.getHeight() * k));
        BufferedImage out = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, l, h);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, l, h, null);
        g.dispose();
        return out;
    }
}

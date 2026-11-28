package bi.gov.titres.util;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class HashUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    private HashUtils() {
    }

    public static String sha256(String valeur) {
        return sha256(valeur.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(byte[] donnees) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(donnees));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String sha256(InputStream in) throws java.io.IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Chaîne aléatoire hexadécimale sûre (2 caractères par octet). */
    public static String aleatoire(int octets) {
        byte[] b = new byte[octets];
        RANDOM.nextBytes(b);
        return HexFormat.of().formatHex(b);
    }
}

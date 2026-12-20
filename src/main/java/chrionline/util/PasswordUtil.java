package chrionline.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utilitaire pour le hachage de mots de passe (SHA-256).
 */
public class PasswordUtil {

    private PasswordUtil() {}

    /**
     * Hache une chaîne en SHA-256 et retourne la représentation hexadécimale.
     * @param input texte brut
     * @return hash hexadécimal (64 chars)
     */
    public static String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : encoded) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 non disponible", e);
        }
    }

    /**
     * Vérifie si un mot de passe brut correspond à un hash stocké.
     */
    public static boolean verifier(String motDePasseBrut, String hashStocke) {
        return hash(motDePasseBrut).equals(hashStocke);
    }
}

package chrionline.db;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * JsonDB — Moteur de persistance Pure Java (zero dépendance externe)
 * Compatible Windows, Linux, macOS.
 *
 * Stocke chaque table dans un fichier texte séparé :
 *   data/utilisateurs.csv
 *   data/produits.csv
 *   data/commandes.csv
 *   data/paiements.csv
 *
 * Format : une ligne par enregistrement. La table utilisateurs utilise ':'.
 * Les autres tables et les anciens fichiers utilisateurs utilisent '§'.
 */
public class JsonDB {

    private static final String SEP      = "§";
    private static final String UTILISATEURS = "utilisateurs";
    private static final String DATA_DIR;

    static {
        DATA_DIR = System.getProperty("user.dir") + File.separator + "data";
        new File(DATA_DIR).mkdirs();
    }

    // Cache en mémoire pour chaque table
    private static final Map<String, List<String[]>> cache = new ConcurrentHashMap<>();

    // ── Lecture ───────────────────────────────────────────────────────────

    /**
     * Charge tous les enregistrements d'une table.
     * @return liste de tableaux de champs (première ligne = en-têtes ignorée si commence par #)
     */
    public static List<String[]> lire(String table) {
        if (cache.containsKey(table)) return new ArrayList<>(cache.get(table));

        List<String[]> rows = new ArrayList<>();
        Path path = Paths.get(DATA_DIR, table + ".csv");
        if (!Files.exists(path)) return rows;

        try {
            List<String> lines = Files.readAllLines(path);
            for (String line : lines) {
                if (line.startsWith("#") || line.isBlank()) continue;
                int ancienSeparateur = line.indexOf(SEP);
                int deuxPoints = line.indexOf(':');
                if (UTILISATEURS.equals(table) && deuxPoints >= 0
                        && (ancienSeparateur < 0 || deuxPoints < ancienSeparateur)) {
                    rows.add(lireUtilisateur(line));
                } else {
                    rows.add(line.split(Pattern.quote(SEP), -1));
                }
            }
        } catch (IOException e) {
            System.err.println("[DB] Erreur lecture " + table + " : " + e.getMessage());
        }
        cache.put(table, rows);
        return new ArrayList<>(rows);
    }

    // ── Écriture ──────────────────────────────────────────────────────────

    /** Insère un nouvel enregistrement et retourne son ID (auto-incrémenté). */
    public static int inserer(String table, String[] champs) {
        List<String[]> rows = lire(table);
        int newId = rows.stream()
            .filter(r -> r.length > 0 && !r[0].isBlank())
            .mapToInt(r -> { try { return Integer.parseInt(r[0].trim()); } catch (Exception e) { return 0; } })
            .max().orElse(0) + 1;

        String[] row = new String[champs.length + 1];
        row[0] = String.valueOf(newId);
        System.arraycopy(champs, 0, row, 1, champs.length);
        rows.add(row);
        ecrire(table, rows);
        return newId;
    }

    /** Insère avec un ID fourni (pour les tables avec UUID comme clé). */
    public static void insererAvecId(String table, String[] champs) {
        List<String[]> rows = lire(table);
        // Vérifier si l'ID existe déjà
        String id = champs[0];
        rows.removeIf(r -> r.length > 0 && r[0].equals(id));
        rows.add(champs);
        ecrire(table, rows);
    }

    /** Met à jour un enregistrement selon son ID (champ[0]). */
    public static boolean mettreAJour(String table, String id, int colonne, String nouvelleValeur) {
        List<String[]> rows = lire(table);
        boolean found = false;
        for (String[] row : rows) {
            if (row.length > 0 && row[0].equals(id)) {
                if (colonne < row.length) {
                    row[colonne] = nouvelleValeur;
                    found = true;
                }
            }
        }
        if (found) ecrire(table, rows);
        return found;
    }

    /** Supprime un enregistrement par son ID. */
    public static boolean supprimer(String table, String id) {
        List<String[]> rows = lire(table);
        int before = rows.size();
        rows.removeIf(r -> r.length > 0 && r[0].equals(id));
        if (rows.size() < before) { ecrire(table, rows); return true; }
        return false;
    }

    /** Recherche par valeur d'un champ. */
    public static List<String[]> rechercher(String table, int colonne, String valeur) {
        return lire(table).stream()
            .filter(r -> r.length > colonne && r[colonne].trim().equalsIgnoreCase(valeur.trim()))
            .collect(Collectors.toList());
    }

    /** Recherche par ID (champ 0). */
    public static String[] trouverParId(String table, String id) {
        return lire(table).stream()
            .filter(r -> r.length > 0 && r[0].trim().equals(id.trim()))
            .findFirst().orElse(null);
    }

    /** Compter les lignes d'une table. */
    public static int compter(String table) {
        return lire(table).size();
    }

    // ── Persistance physique ──────────────────────────────────────────────

    private static void ecrire(String table, List<String[]> rows) {
        cache.put(table, rows);
        Path path = Paths.get(DATA_DIR, table + ".csv");
        try (BufferedWriter bw = Files.newBufferedWriter(path)) {
            bw.write("# ChriOnline DB — Table: " + table);
            bw.newLine();
            for (String[] row : rows) {
                bw.write(UTILISATEURS.equals(table)
                        ? Arrays.stream(row).map(JsonDB::champUtilisateur).collect(Collectors.joining(":"))
                        : String.join(SEP, row));
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("[DB] Erreur écriture " + table + " : " + e.getMessage());
        }
    }

    private static String champUtilisateur(String champ) {
        if (champ.indexOf(':') < 0 && champ.indexOf('"') < 0) return champ;
        return "\"" + champ.replace("\"", "\"\"") + "\"";
    }

    private static String[] lireUtilisateur(String ligne) {
        List<String> champs = new ArrayList<>();
        StringBuilder champ = new StringBuilder();
        boolean entreGuillemets = false;
        for (int i = 0; i < ligne.length(); i++) {
            char caractere = ligne.charAt(i);
            if (caractere == '"') {
                if (entreGuillemets && i + 1 < ligne.length() && ligne.charAt(i + 1) == '"') {
                    champ.append('"');
                    i++;
                } else {
                    entreGuillemets = !entreGuillemets;
                }
            } else if (caractere == ':' && !entreGuillemets) {
                champs.add(champ.toString());
                champ.setLength(0);
            } else {
                champ.append(caractere);
            }
        }
        champs.add(champ.toString());
        return champs.toArray(String[]::new);
    }

    /** Vide le cache (utile après modifications directes). */
    public static void viderCache(String table) {
        cache.remove(table);
    }

    /** Échappe une valeur pour éviter les conflits avec le séparateur. */
    public static String esc(String val) {
        if (val == null) return "";
        return val.replace(SEP, " ").replace("\n", " ").replace("\r", "");
    }

    // ── Import du séparateur ──────────────────────────────────────────────
    private static class Pattern {
        static String quote(String s) { return java.util.regex.Pattern.quote(s); }
    }
}

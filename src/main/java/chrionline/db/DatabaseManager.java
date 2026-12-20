package chrionline.db;

/**
 * DatabaseManager — initialise la base JsonDB cross-platform
 */
public class DatabaseManager {

    private DatabaseManager() {}

    public static void initialiserBase() {
        System.out.println("[DB] Initialisation -> " + System.getProperty("user.dir") + "/data");
        insererDonneesDemo();
        System.out.println("[DB] Base de donnees prete.");
    }

    private static void insererDonneesDemo() {
        if (JsonDB.compter("produits") > 0) return;
        System.out.println("[DB] Insertion donnees demo...");
        String[][] produits = {
            {"Laptop Dell XPS",      "Ordinateur portable 15 pouces 16Go RAM", "8500.0", "10", "Informatique"},
            {"Souris Logitech MX",   "Souris sans fil ergonomique",             "350.0",  "25", "Informatique"},
            {"Clavier Mecanique",    "Clavier RGB switches Cherry MX",          "600.0",  "15", "Informatique"},
            {"Casque Sony WH-1000",  "Casque Bluetooth reduction de bruit",     "1200.0",  "8", "Audio"},
            {"Webcam Logitech C920", "Webcam Full HD 1080p",                    "450.0",  "20", "Peripheriques"},
            {"Imprimante HP LaserJet","Imprimante laser monochrome WiFi",       "1800.0",  "6", "Informatique"},
            {"Ecran Samsung 27",     "Ecran IPS 4K 144Hz HDR DisplayPort",     "2800.0",  "5", "Informatique"},
            {"Disque SSD 1To",       "SSD NVMe PCIe Gen4 lecture 7000MB/s",     "950.0", "12", "Informatique"},
        };
        for (String[] p : produits) {
            JsonDB.inserer("produits", new String[]{
                JsonDB.esc(p[0]), JsonDB.esc(p[1]), p[2], p[3], JsonDB.esc(p[4])
            });
        }
        System.out.println("[DB] " + produits.length + " produits inseres.");
    }

    public static void fermer() {
        System.out.println("[DB] Base de donnees fermee.");
    }
}

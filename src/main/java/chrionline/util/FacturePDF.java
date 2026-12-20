package chrionline.util;

import chrionline.model.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Générateur de facture — format HTML imprimable (ouvre dans le navigateur)
 * Compatible Windows / Linux / macOS sans dépendance externe.
 */
public class FacturePDF {

    private static final DateTimeFormatter FMT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * Génère une facture HTML et l'ouvre dans le navigateur par défaut.
     * @return chemin du fichier généré
     */
    public static String generer(Utilisateur utilisateur, Commande commande,
                                  Paiement paiement, List<LignePanier> lignes) {

        String idFacture = "FCT-" + commande.getIdCommande().substring(0, 8).toUpperCase();
        String dateStr   = LocalDateTime.now().format(FMT);
        double subtotal  = commande.getMontantTotal();
        double tva       = subtotal * 0.20;
        double total     = subtotal + tva;

        // Construire les lignes du tableau
        StringBuilder rows = new StringBuilder();
        for (LignePanier l : lignes) {
            rows.append(String.format("""
                <tr>
                  <td>%s</td>
                  <td style="color:#7F8C8D;font-size:12px;">%s</td>
                  <td class="center">%d</td>
                  <td class="right">%.2f MAD</td>
                  <td class="right"><b>%.2f MAD</b></td>
                </tr>
                """,
                l.getProduit().getNom(),
                l.getProduit().getDescription(),
                l.getQuantite(),
                l.getProduit().getPrix(),
                l.getSousTotal()
            ));
        }

        String modePaiement = (paiement != null && paiement.getModePaiement() ==
            Paiement.ModePaiement.CARTE_BANCAIRE) ? "Carte bancaire" : "Paiement fictif";

        String html = """
            <!DOCTYPE html>
            <html lang="fr">
            <head>
            <meta charset="UTF-8">
            <title>Facture %s — ChriOnline</title>
            <style>
              * { box-sizing: border-box; margin: 0; padding: 0; }
              body { font-family: 'Segoe UI', Arial, sans-serif; background: #f5f5f5; padding: 30px; color: #333; }
              .invoice { max-width: 800px; margin: 0 auto; background: white; border-radius: 8px; overflow: hidden; box-shadow: 0 2px 20px rgba(0,0,0,0.1); }
              .header { background: #FF6B35; padding: 30px 40px; display: flex; justify-content: space-between; align-items: center; }
              .header h1 { color: white; font-size: 28px; font-weight: 800; }
              .header .tagline { color: rgba(255,255,255,0.8); font-size: 13px; margin-top: 4px; }
              .header .invoice-id { text-align: right; color: white; }
              .header .invoice-id .num { font-size: 22px; font-weight: 700; }
              .header .invoice-id .date { font-size: 12px; opacity: 0.8; margin-top: 4px; }
              .body { padding: 32px 40px; }
              .parties { display: flex; justify-content: space-between; margin-bottom: 28px; }
              .party { width: 48%%; }
              .party h3 { font-size: 11px; text-transform: uppercase; letter-spacing: 1px; color: #FF6B35; margin-bottom: 8px; border-bottom: 2px solid #FF6B35; padding-bottom: 4px; }
              .party p { font-size: 13px; line-height: 1.8; color: #555; }
              .party .name { font-size: 15px; font-weight: 700; color: #2C3E50; }
              table { width: 100%%; border-collapse: collapse; margin-bottom: 24px; }
              thead th { background: #2C3E50; color: white; padding: 10px 12px; font-size: 12px; text-align: left; }
              thead th.center { text-align: center; }
              thead th.right { text-align: right; }
              tbody tr:nth-child(even) { background: #FFF8F2; }
              tbody td { padding: 10px 12px; font-size: 13px; border-bottom: 1px solid #f0f0f0; }
              td.center { text-align: center; }
              td.right { text-align: right; }
              .totals { margin-left: auto; width: 280px; }
              .totals table { margin-bottom: 0; }
              .totals td { padding: 6px 10px; font-size: 13px; border: none; }
              .totals .total-row td { background: #FF6B35; color: white; font-weight: 700; font-size: 15px; border-radius: 4px; }
              .payment { background: #f9f9f9; border: 1px solid #e0e0e0; border-radius: 6px; padding: 16px 20px; margin-top: 20px; }
              .payment h3 { font-size: 12px; color: #FF6B35; text-transform: uppercase; margin-bottom: 8px; }
              .payment p { font-size: 13px; color: #555; margin: 3px 0; }
              .footer { background: #2C3E50; padding: 16px 40px; text-align: center; }
              .footer p { color: rgba(255,255,255,0.6); font-size: 11px; }
              .status-badge { display: inline-block; background: #27AE60; color: white; padding: 3px 10px; border-radius: 99px; font-size: 11px; font-weight: 700; }
              @media print { body { background: white; padding: 0; } .invoice { box-shadow: none; } }
            </style>
            </head>
            <body>
            <div class="invoice">
              <div class="header">
                <div>
                  <h1>🛒 ChriOnline</h1>
                  <div class="tagline">Votre boutique en ligne — UAE-ENSATé 2026</div>
                </div>
                <div class="invoice-id">
                  <div class="num">FACTURE</div>
                  <div class="num">%s</div>
                  <div class="date">Émise le %s</div>
                </div>
              </div>

              <div class="body">
                <div class="parties">
                  <div class="party">
                    <h3>Vendeur</h3>
                    <p class="name">ChriOnline SARL</p>
                    <p>Département GI-Mod. SSI-AT<br>UAE-ENSATé, Maroc<br>contact@chrionline.ma</p>
                  </div>
                  <div class="party">
                    <h3>Client</h3>
                    <p class="name">%s</p>
                    <p>%s<br>%s<br><span class="status-badge">✓ Compte vérifié</span></p>
                  </div>
                </div>

                <table>
                  <thead>
                    <tr>
                      <th style="width:30%%">Produit</th>
                      <th style="width:30%%">Description</th>
                      <th class="center" style="width:8%%">Qté</th>
                      <th class="right" style="width:16%%">Prix unit.</th>
                      <th class="right" style="width:16%%">Sous-total</th>
                    </tr>
                  </thead>
                  <tbody>
                    %s
                  </tbody>
                </table>

                <div class="totals">
                  <table>
                    <tr><td>Sous-total HT</td><td class="right">%.2f MAD</td></tr>
                    <tr><td>TVA (20%%)</td><td class="right">%.2f MAD</td></tr>
                    <tr class="total-row"><td><b>TOTAL TTC</b></td><td class="right"><b>%.2f MAD</b></td></tr>
                  </table>
                </div>

                <div class="payment">
                  <h3>Informations de paiement</h3>
                  <p><b>Mode :</b> %s</p>
                  <p><b>Statut :</b> <span class="status-badge">✓ ACCEPTÉ</span></p>
                  <p><b>N° commande :</b> %s</p>
                  <p><b>N° transaction :</b> %s</p>
                </div>
              </div>

              <div class="footer">
                <p>Merci pour votre achat ! Cette facture a été générée automatiquement par ChriOnline.</p>
                <p style="margin-top:4px;">© 2026 ChriOnline — Tous droits réservés</p>
              </div>
            </div>
            <div style="text-align:center;margin-top:16px;">
              <button onclick="window.print()" style="background:#FF6B35;color:white;border:none;padding:10px 24px;border-radius:6px;font-size:14px;cursor:pointer;font-weight:700;">🖨  Imprimer / Sauvegarder en PDF</button>
            </div>
            </body>
            </html>
            """.formatted(
                idFacture, idFacture, dateStr,
                utilisateur.getNom(),
                utilisateur.getEmail(),
                utilisateur.getAdresse() != null ? utilisateur.getAdresse() : "Adresse non renseignée",
                rows.toString(),
                subtotal, tva, total,
                modePaiement,
                commande.getIdCommande(),
                paiement != null ? paiement.getIdPaiement() : "N/A"
            );

        // Écrire le fichier HTML
        String fileName = "facture_" + idFacture + ".html";
        String filePath = System.getProperty("user.dir") + File.separator + fileName;
        try (FileWriter fw = new FileWriter(filePath)) {
            fw.write(html);
            System.out.println("[FACTURE] Générée : " + filePath);
        } catch (IOException e) {
            System.err.println("[FACTURE] Erreur : " + e.getMessage());
        }

        // Ouvrir dans le navigateur
        try {
            java.awt.Desktop.getDesktop().open(new File(filePath));
        } catch (Exception e) {
            System.out.println("[FACTURE] Ouvrez manuellement : " + filePath);
        }

        return filePath;
    }
}

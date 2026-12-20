package chrionline.service;

import javax.crypto.AEADBadTagException;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Consumer;

/** Terminal de paiement fictif sur la boucle locale. */
public final class SimulateurPaiementChiffre {
    private static final SecureRandom ALEA = new SecureRandom();
    private static final int TAILLE_MAX_BLOC = 2048;
    private static final int DELAI_MS = 5000;
    private static final int NONCE_OCTETS = 12;
    private static final int TAG_OCTETS = 16;
    private static final byte REQUETE = 1;
    private static final byte REPONSE = 2;
    private static final OAEPParameterSpec OAEP = new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);
    private static final PSSParameterSpec PSS =
            new PSSParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, 32, 1);
    private static KeyPair identiteDuServeur;

    private SimulateurPaiementChiffre() {}

    private record Journal(Consumer<String> sortie) {
        void ligne(String format, Object... arguments) {
            sortie.accept(format.formatted(arguments));
        }

        void bloc(String cote, String description, byte[] bloc) {
            ligne("[%s PAIEMENT] %s (%d octets) · hex %s", cote, description,
                    bloc.length, HexFormat.of().formatHex(bloc, 0, Math.min(bloc.length, 32)));
        }
    }

    private enum Statut {
        REFUSE(0, "REFUSÉ"),
        ACCEPTE(1, "ACCEPTÉ");

        private final byte code;
        private final String libelle;

        Statut(int code, String libelle) {
            this.code = (byte) code;
            this.libelle = libelle;
        }
    }

    public enum Decision {
        ACCEPTE, REFUSE, SIGNATURE_REJETEE
    }

    public record ClePublique(String empreinte, String pem) {}

    public record ResultatPaiement(Decision decision, ClePublique cleAttendue, ClePublique cleSignataire) {}

    public record CarteFictive(String numero, String porteur, String expiration, String cvv) {
        public String erreurFormulaire() {
            if (!numero.matches("[0-9]{13,19}")) return "Saisissez 13 à 19 chiffres pour la carte fictive.";
            if (porteur.isBlank() || porteur.length() > 100) return "Saisissez un nom fictif de 1 à 100 caractères.";
            if (!expiration.matches("(0[1-9]|1[0-2])/[0-9]{2}")) return "Date d’expiration invalide (MM/AA).";
            YearMonth echeance = YearMonth.of(2000 + Integer.parseInt(expiration.substring(3)),
                    Integer.parseInt(expiration.substring(0, 2)));
            if (echeance.isBefore(YearMonth.now())) return "La date de la carte est expirée.";
            if (!cvv.matches("[0-9]{3,4}")) return "Saisissez un CVV fictif de 3 à 4 chiffres.";
            return null;
        }

        @Override
        public String toString() {
            return "CarteFictive[données masquées]";
        }
    }

    public static boolean simuler(CarteFictive carte, long montantCentimes)
            throws IOException, GeneralSecurityException {
        return simuler(carte, montantCentimes, false);
    }

    public static boolean simuler(CarteFictive carte, long montantCentimes, boolean observer)
            throws IOException, GeneralSecurityException {
        return simuler(carte, montantCentimes, observer, false, System.out::println);
    }

    public static boolean simuler(CarteFictive carte, long montantCentimes, boolean observer,
                                  boolean fauxServeur, Consumer<String> sortie)
            throws IOException, GeneralSecurityException {
        ResultatPaiement resultat = verifierPaiement(carte, montantCentimes, observer, fauxServeur, sortie);
        if (resultat.decision() == Decision.SIGNATURE_REJETEE) {
            throw new SignatureException("Signature du terminal invalide.");
        }
        return resultat.decision() == Decision.ACCEPTE;
    }

    public static ResultatPaiement verifierPaiement(CarteFictive carte, long montantCentimes, boolean observer,
                                                   boolean fauxServeur, Consumer<String> sortie)
            throws IOException, GeneralSecurityException {
        String erreur = carte.erreurFormulaire();
        if (erreur != null || montantCentimes <= 0) {
            throw new IllegalArgumentException(erreur == null ? "Montant invalide." : erreur);
        }
        Journal journal = new Journal(sortie);
        var generateurRsa = KeyPairGenerator.getInstance("RSA");
        generateurRsa.initialize(2048);
        KeyPair enveloppe = generateurRsa.generateKeyPair();
        KeyPair identiteTerminal = identiteDeConfiance(generateurRsa);
        KeyPair identiteSignature = fauxServeur ? generateurRsa.generateKeyPair() : identiteTerminal;
        ClePublique cleAttendue = presenterCle(identiteTerminal.getPublic());
        ClePublique cleSignataire = fauxServeur ? presenterCle(identiteSignature.getPublic()) : cleAttendue;
        var generateurAes = KeyGenerator.getInstance("AES");
        generateurAes.init(256);
        SecretKey cleAes = generateurAes.generateKey();
        byte[] cleBrute = cleAes.getEncoded();
        byte[] cleProtegee;
        try {
            cleProtegee = rsa(Cipher.ENCRYPT_MODE, enveloppe.getPublic(), cleBrute);
        } finally {
            Arrays.fill(cleBrute, (byte) 0);
        }
        UUID id = UUID.randomUUID();
        byte[] clair = serialiser(carte, montantCentimes, id);
        byte[] requete;
        try {
            requete = chiffrer(cleAes, REQUETE, clair);
        } finally {
            Arrays.fill(clair, (byte) 0);
        }

        // Les clés publiques sont remises au client par le démarrage local, en dehors du socket.
        InetAddress boucleLocale = InetAddress.getLoopbackAddress();
        try (ServerSocket ecoute = new ServerSocket(0, 1, boucleLocale);
             Socket client = new Socket()) {
            ecoute.setSoTimeout(DELAI_MS);
            int port = ecoute.getLocalPort();
            journal.ligne("[CLIENT PAIEMENT] Port %d · requête AES-256-GCM · clé enveloppée RSA-OAEP (%d octets)",
                    port, cleProtegee.length);
            journal.bloc("CLIENT", "Requête chiffrée", requete);
            if (fauxServeur) {
                journal.ligne("[CLIENT PAIEMENT] Empreinte de la clé publique de confiance : %s.",
                        cleAttendue.empreinte());
            }
            Thread.startVirtualThread(() -> traiter(ecoute, enveloppe, identiteSignature, fauxServeur, journal));
            client.connect(new InetSocketAddress(boucleLocale, port), DELAI_MS);
            client.setSoTimeout(DELAI_MS);
            var versServeur = new DataOutputStream(client.getOutputStream());
            var entree = new DataInputStream(client.getInputStream());
            envoyerRequete(versServeur, cleProtegee, requete);
            // L’observateur reçoit exclusivement des copies des octets envoyés.
            if (observer) {
                demonstrerObservation(port, cleProtegee.clone(), requete.clone(), journal);
            }
            Statut statut;
            try {
                statut = recevoirReponse(entree, cleAes, identiteTerminal.getPublic(), journal);
            } catch (SignatureException e) {
                return new ResultatPaiement(Decision.SIGNATURE_REJETEE, cleAttendue, cleSignataire);
            }
            if (fauxServeur) throw new GeneralSecurityException("La signature du faux serveur aurait dû être rejetée.");
            return new ResultatPaiement(statut == Statut.ACCEPTE ? Decision.ACCEPTE : Decision.REFUSE,
                    cleAttendue, cleSignataire);
        }
    }

    private static void envoyerRequete(DataOutputStream sortie, byte[] cleProtegee, byte[] requete) throws IOException {
        ecrireBloc(sortie, cleProtegee);
        ecrireBloc(sortie, requete);
        sortie.flush();
    }

    private static Statut recevoirReponse(DataInputStream entree, SecretKey cleAes, PublicKey cleSignature, Journal journal)
            throws IOException, GeneralSecurityException {
        byte[] reponse = lireBloc(entree);
        byte[] preuve = lireBloc(entree);
        journal.bloc("CLIENT", "Réponse chiffrée reçue", reponse);
        Signature verification = signaturePss();
        verification.initVerify(cleSignature);
        verification.update(reponse);
        try {
            if (!verification.verify(preuve)) throw new SignatureException("Signature du terminal invalide.");
        } catch (SignatureException e) {
            journal.ligne("[CLIENT PAIEMENT] Signature RSA-PSS rejetée · réponse écartée avant déchiffrement.");
            throw e;
        }
        byte[] message = dechiffrer(cleAes, REPONSE, reponse);
        if (message.length == 1) {
            for (Statut statut : Statut.values()) {
                if (message[0] == statut.code) {
                    journal.ligne("[CLIENT PAIEMENT] Signature RSA-PSS vérifiée · réponse AES-GCM déchiffrée · %s (simulation)",
                            statut.libelle);
                    return statut;
                }
            }
        }
        throw new IOException("Réponse de paiement invalide.");
    }

    private static String empreinte(PublicKey cle) throws GeneralSecurityException {
        byte[] empreinte = MessageDigest.getInstance("SHA-256").digest(cle.getEncoded());
        return HexFormat.of().formatHex(empreinte, 0, 8);
    }

    private static synchronized KeyPair identiteDeConfiance(KeyPairGenerator generateurRsa) {
        if (identiteDuServeur == null) identiteDuServeur = generateurRsa.generateKeyPair();
        return identiteDuServeur;
    }

    private static ClePublique presenterCle(PublicKey cle) throws GeneralSecurityException {
        String corps = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(cle.getEncoded());
        return new ClePublique(empreinte(cle), "-----BEGIN PUBLIC KEY-----\n" + corps + "\n-----END PUBLIC KEY-----");
    }

    private static void demonstrerObservation(int port, byte[] cleProtegee, byte[] requete, Journal journal)
            throws GeneralSecurityException {
        journal.ligne("[OBSERVATEUR PAIEMENT] Port %d · copie locale du même échange.", port);
        journal.bloc("OBSERVATEUR", "Copie de la requête chiffrée", requete);
        journal.bloc("OBSERVATEUR", "Clé AES enveloppée", cleProtegee);

        KeyPairGenerator rsaObservateur = KeyPairGenerator.getInstance("RSA");
        rsaObservateur.initialize(2048);
        try {
            byte[] cle = rsa(Cipher.DECRYPT_MODE, rsaObservateur.generateKeyPair().getPrivate(), cleProtegee);
            Arrays.fill(cle, (byte) 0);
            throw new GeneralSecurityException("L’enveloppe RSA aurait dû être rejetée.");
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            journal.ligne("[OBSERVATEUR PAIEMENT] Mauvaise clé privée RSA. Clé de transaction inaccessible.");
        }

        KeyGenerator aesObservateur = KeyGenerator.getInstance("AES");
        aesObservateur.init(256);
        try {
            byte[] clair = dechiffrer(aesObservateur.generateKey(), REQUETE, requete);
            Arrays.fill(clair, (byte) 0);
            throw new GeneralSecurityException("Le tag GCM aurait dû être rejeté.");
        } catch (AEADBadTagException e) {
            journal.ligne("[OBSERVATEUR PAIEMENT] Mauvaise clé AES. GCM rejette le bloc sans livrer de données.");
        }
    }

    private static void traiter(ServerSocket ecoute, KeyPair enveloppe, KeyPair cleSignature,
                                boolean fauxServeur, Journal journal) {
        try (Socket connexion = ecoute.accept()) {
            ecoute.close();
            connexion.setSoTimeout(DELAI_MS);
            var entree = new DataInputStream(connexion.getInputStream());
            var sortie = new DataOutputStream(connexion.getOutputStream());
            repondre(entree, sortie, enveloppe, cleSignature, fauxServeur, journal);
        } catch (IOException | GeneralSecurityException e) {
            journal.ligne("[SERVEUR PAIEMENT] Échange interrompu ou invalide.");
        }
    }

    private static void repondre(DataInputStream entree, DataOutputStream sortie, KeyPair enveloppe, KeyPair cleSignature,
                                 boolean fauxServeur, Journal journal)
            throws IOException, GeneralSecurityException {
        byte[] enveloppee = lireBloc(entree);
        byte[] requete = lireBloc(entree);
        journal.bloc("SERVEUR", "Requête chiffrée reçue", requete);
        byte[] brute = rsa(Cipher.DECRYPT_MODE, enveloppe.getPrivate(), enveloppee);
        SecretKey cleAes;
        try {
            if (brute.length != 32) throw new GeneralSecurityException("Taille de clé AES incorrecte.");
            cleAes = new SecretKeySpec(brute, "AES");
        } finally {
            Arrays.fill(brute, (byte) 0);
        }
        journal.ligne("[SERVEUR PAIEMENT] Clé AES récupérée avec la clé privée RSA-OAEP.");
        Statut statut = traiterRequete(cleAes, requete, journal);
        byte[] reponse = chiffrer(cleAes, REPONSE, new byte[]{statut.code});
        Signature signature = signaturePss();
        signature.initSign(cleSignature.getPrivate());
        signature.update(reponse);
        byte[] preuve = signature.sign();
        if (fauxServeur) {
            journal.ligne("[FAUX SERVEUR] Réponse signée avec sa propre clé RSA · empreinte %s.",
                    empreinte(cleSignature.getPublic()));
        }
        journal.bloc("SERVEUR", "Réponse chiffrée et signée RSA-PSS", reponse);
        ecrireBloc(sortie, reponse);
        ecrireBloc(sortie, preuve);
        sortie.flush();
    }

    private static Statut traiterRequete(SecretKey cleAes, byte[] requete, Journal journal)
            throws IOException, GeneralSecurityException {
        byte[] clair;
        try {
            clair = dechiffrer(cleAes, REQUETE, requete);
        } catch (AEADBadTagException e) {
            journal.ligne("[SERVEUR PAIEMENT] Tag AES-GCM invalide · requête rejetée avant lecture · paiement fictif refusé.");
            return Statut.REFUSE;
        }
        try (var message = new DataInputStream(new ByteArrayInputStream(clair))) {
            UUID id = new UUID(message.readLong(), message.readLong());
            long montant = message.readLong();
            CarteFictive carte = new CarteFictive(message.readUTF(), message.readUTF(), message.readUTF(), message.readUTF());
            if (montant <= 0 || carte.erreurFormulaire() != null || message.available() != 0) {
                return Statut.REFUSE;
            }
            journal.ligne("[SERVEUR PAIEMENT] Tag AES-GCM vérifié · montant déchiffré %s MAD · carte masquée.",
                    BigDecimal.valueOf(montant, 2).toPlainString());
            journal.ligne("[SERVEUR PAIEMENT] Demande %s vérifiée · réponse prête.", id);
            return Statut.ACCEPTE;
        } finally {
            Arrays.fill(clair, (byte) 0);
        }
    }

    private static byte[] serialiser(CarteFictive carte, long montantCentimes, UUID id) throws IOException {
        var octets = new ByteArrayOutputStream();
        var sortie = new DataOutputStream(octets);
        sortie.writeLong(id.getMostSignificantBits());
        sortie.writeLong(id.getLeastSignificantBits());
        sortie.writeLong(montantCentimes);
        sortie.writeUTF(carte.numero());
        sortie.writeUTF(carte.porteur());
        sortie.writeUTF(carte.expiration());
        sortie.writeUTF(carte.cvv());
        return octets.toByteArray();
    }

    private static byte[] rsa(int mode, Key cle, byte[] donnees) throws GeneralSecurityException {
        Cipher rsa = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
        rsa.init(mode, cle, OAEP);
        return rsa.doFinal(donnees);
    }

    private static Signature signaturePss() throws GeneralSecurityException {
        Signature signature = Signature.getInstance("RSASSA-PSS");
        signature.setParameter(PSS);
        return signature;
    }

    private static byte[] chiffrer(SecretKey cle, byte sens, byte[] clair) throws GeneralSecurityException {
        byte[] nonce = new byte[NONCE_OCTETS];
        ALEA.nextBytes(nonce);
        nonce[0] = sens;
        Cipher aes = aes(Cipher.ENCRYPT_MODE, cle, sens, nonce);
        byte[] chiffre = aes.doFinal(clair);
        byte[] bloc = Arrays.copyOf(nonce, nonce.length + chiffre.length);
        System.arraycopy(chiffre, 0, bloc, nonce.length, chiffre.length);
        return bloc;
    }

    private static byte[] dechiffrer(SecretKey cle, byte sens, byte[] bloc) throws GeneralSecurityException {
        if (bloc.length < NONCE_OCTETS + TAG_OCTETS || bloc[0] != sens) {
            throw new GeneralSecurityException("Bloc AES-GCM invalide.");
        }
        return aes(Cipher.DECRYPT_MODE, cle, sens, Arrays.copyOf(bloc, NONCE_OCTETS))
                .doFinal(bloc, NONCE_OCTETS, bloc.length - NONCE_OCTETS);
    }

    private static Cipher aes(int mode, SecretKey cle, byte sens, byte[] nonce) throws GeneralSecurityException {
        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        aes.init(mode, cle, new GCMParameterSpec(TAG_OCTETS * Byte.SIZE, nonce));
        aes.updateAAD(new byte[]{sens});
        return aes;
    }

    private static void ecrireBloc(DataOutputStream sortie, byte[] bloc) throws IOException {
        sortie.writeInt(bloc.length);
        sortie.write(bloc);
    }

    private static byte[] lireBloc(DataInputStream entree) throws IOException {
        int longueur = entree.readInt();
        if (longueur < 1 || longueur > TAILLE_MAX_BLOC) throw new IOException("Taille de bloc invalide.");
        byte[] bloc = entree.readNBytes(longueur);
        if (bloc.length != longueur) throw new EOFException("Bloc incomplet.");
        return bloc;
    }
}

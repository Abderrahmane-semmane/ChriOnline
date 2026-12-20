package chrionline.util;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;

/** Exercices défensifs sur des enregistrements TLS synthétiques, en mémoire. */
public final class DemonstrationTls {
    private static final String COMMANDE = "RECHERCHER|DEMO_CHRIONLINE";
    private static final ByteBuffer VIDE = ByteBuffer.allocate(0);

    private DemonstrationTls() {}

    public static void executer() throws SSLException {
        SSLEngine client = TransportTls.moteur(true);
        SSLEngine serveur = TransportTls.moteur(false);
        negocier(client, serveur);
        System.out.println("Connexion : " + client.getSession().getProtocol()
                + " / " + client.getSession().getCipherSuite());
        System.out.println("Commande avant chiffrement : " + COMMANDE);

        byte[] premier = chiffrer(client);
        byte[] second = chiffrer(client);
        System.out.println("Enregistrement TLS 1 (hex) : " + HexFormat.of().formatHex(premier));
        System.out.println("Enregistrement TLS 2 (hex) : " + HexFormat.of().formatHex(second));
        verifier(!new String(premier, StandardCharsets.ISO_8859_1).contains(COMMANDE),
                "La commande est absente des octets TLS en clair.");
        verifier(!Arrays.equals(premier, second),
                "Deux envois de la même commande produisent des octets différents.");

        ByteBuffer clair = ByteBuffer.allocate(serveur.getSession().getApplicationBufferSize());
        SSLEngineResult result = serveur.unwrap(ByteBuffer.wrap(premier), clair);
        clair.flip();
        String recu = StandardCharsets.UTF_8.decode(clair).toString();
        verifier(result.getStatus() == SSLEngineResult.Status.OK && COMMANDE.equals(recu),
                "Enregistrement intact — commande reçue : " + recu);

        clair.clear();
        ByteBuffer incomplet = ByteBuffer.wrap(second, 0, second.length - 1);
        result = serveur.unwrap(incomplet, clair);
        verifier(result.getStatus() == SSLEngineResult.Status.BUFFER_UNDERFLOW && clair.position() == 0,
                "Enregistrement tronqué — en attente des octets manquants, sans commande livrée.");

        byte[] copie = second.clone();
        copie[copie.length - 1] ^= 1;
        try {
            serveur.unwrap(ByteBuffer.wrap(copie), clair);
        } catch (SSLException e) {
            verifier(clair.position() == 0,
                    "Un bit altéré — TLS rejette l’enregistrement, sans commande livrée.");
            return;
        }
        throw new IllegalStateException("Échec : l’enregistrement altéré a été accepté.");
    }

    private static byte[] chiffrer(SSLEngine moteur) throws SSLException {
        ByteBuffer source = StandardCharsets.UTF_8.encode(COMMANDE);
        ByteBuffer sortie = ByteBuffer.allocate(moteur.getSession().getPacketBufferSize());
        SSLEngineResult result = moteur.wrap(source, sortie);
        if (source.hasRemaining() || result.getStatus() != SSLEngineResult.Status.OK) {
            throw new SSLException("Enregistrement de démonstration incomplet.");
        }
        return Arrays.copyOf(sortie.array(), sortie.position());
    }

    private static void negocier(SSLEngine client, SSLEngine serveur) throws SSLException {
        ByteBuffer versServeur = ByteBuffer.allocate(64 * 1024);
        ByteBuffer versClient = ByteBuffer.allocate(64 * 1024);
        client.beginHandshake();
        serveur.beginHandshake();
        for (int tour = 0; tour < 100; tour++) {
            avancer(client, versClient, versServeur);
            avancer(serveur, versServeur, versClient);
            if (client.getHandshakeStatus() == SSLEngineResult.HandshakeStatus.NOT_HANDSHAKING
                    && serveur.getHandshakeStatus() == SSLEngineResult.HandshakeStatus.NOT_HANDSHAKING
                    && versServeur.position() == 0 && versClient.position() == 0) {
                return;
            }
        }
        throw new SSLException("La négociation TLS en mémoire n’a pas abouti.");
    }

    private static void avancer(SSLEngine moteur, ByteBuffer entree, ByteBuffer sortie)
            throws SSLException {
        switch (moteur.getHandshakeStatus()) {
            case NEED_TASK -> {
                Runnable tache;
                while ((tache = moteur.getDelegatedTask()) != null) tache.run();
            }
            case NEED_WRAP -> {
                if (moteur.wrap(VIDE, sortie).getStatus() != SSLEngineResult.Status.OK) {
                    throw new SSLException("Impossible de produire un message de négociation.");
                }
            }
            case NEED_UNWRAP, NEED_UNWRAP_AGAIN, NOT_HANDSHAKING -> {
                entree.flip();
                if (entree.hasRemaining()
                        || moteur.getHandshakeStatus() == SSLEngineResult.HandshakeStatus.NEED_UNWRAP_AGAIN) {
                    ByteBuffer clair = ByteBuffer.allocate(moteur.getSession().getApplicationBufferSize());
                    SSLEngineResult.Status statut = moteur.unwrap(entree, clair).getStatus();
                    if (statut != SSLEngineResult.Status.OK && statut != SSLEngineResult.Status.BUFFER_UNDERFLOW) {
                        throw new SSLException("Message de négociation TLS indisponible : " + statut);
                    }
                }
                entree.compact();
            }
            case FINISHED -> throw new IllegalStateException("État TLS inattendu.");
        }
    }

    private static void verifier(boolean conforme, String message) {
        if (!conforme) throw new IllegalStateException("Échec : " + message);
        System.out.println("[OK] " + message);
    }
}

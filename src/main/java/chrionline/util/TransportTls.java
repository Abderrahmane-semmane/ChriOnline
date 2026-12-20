package chrionline.util;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.net.InetAddress;
import java.security.NoSuchAlgorithmException;

public final class TransportTls {
    private static final String[] PROTOCOLES = {"TLSv1.3"};

    static {
        String motDePasse = System.getenv("CHRIONLINE_TLS_PASSWORD");
        if (motDePasse != null) {
            if (System.getProperty("javax.net.ssl.keyStore") != null) {
                System.setProperty("javax.net.ssl.keyStorePassword", motDePasse);
            }
            if (System.getProperty("javax.net.ssl.trustStore") != null) {
                System.setProperty("javax.net.ssl.trustStorePassword", motDePasse);
            }
        }
    }

    private TransportTls() {}

    public static SSLServerSocket ecouter(InetAddress adresse, int port) throws IOException {
        SSLServerSocket socket = (SSLServerSocket) contexte().getServerSocketFactory()
                .createServerSocket(port, 50, adresse);
        socket.setEnabledProtocols(PROTOCOLES);
        return socket;
    }

    public static SSLSocket connecter(String hote, int port) throws IOException {
        SSLSocket socket = (SSLSocket) contexte().getSocketFactory().createSocket(hote, port);
        try {
            socket.setSSLParameters(parametresClient(socket.getSSLParameters()));
            socket.setSoTimeout(5000);
            socket.startHandshake();
            socket.setSoTimeout(0);
            return socket;
        } catch (IOException | RuntimeException e) {
            try {
                socket.close();
            } catch (IOException fermeture) {
                e.addSuppressed(fermeture);
            }
            throw e;
        }
    }

    public static SSLEngine moteur(boolean client) {
        SSLEngine moteur = client ? contexte().createSSLEngine("localhost", 9090)
                : contexte().createSSLEngine();
        moteur.setUseClientMode(client);
        if (client) {
            moteur.setSSLParameters(parametresClient(moteur.getSSLParameters()));
        } else {
            moteur.setEnabledProtocols(PROTOCOLES);
        }
        return moteur;
    }

    private static SSLParameters parametresClient(SSLParameters parametres) {
        parametres.setProtocols(PROTOCOLES);
        parametres.setEndpointIdentificationAlgorithm("HTTPS");
        return parametres;
    }

    private static SSLContext contexte() {
        try {
            return SSLContext.getDefault();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Configuration TLS indisponible.", e);
        }
    }
}

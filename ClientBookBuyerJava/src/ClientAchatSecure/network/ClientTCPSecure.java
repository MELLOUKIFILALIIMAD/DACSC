package ClientAchatSecure.network;

import ClientAchat.network.ClientException;
import ClientAchat.protocol.Reponse;
import ClientAchat.protocol.Requete;

import javax.crypto.SecretKey;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import java.security.PrivateKey;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import java.net.InetSocketAddress;
import java.net.Socket;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

public class ClientTCPSecure {

    private final String ipServeur;
    private final int portServeur;

    private Socket socket;
    private ObjectOutputStream sortie;
    private ObjectInputStream entree;

    private SecretKey cleSession;

    public ClientTCPSecure(String ip, int port) {
        this.ipServeur = ip;
        this.portServeur = port;
    }

    // Connexion au serveur
    public synchronized void connecter() throws IOException {

        if (socket != null && !socket.isClosed()) {
            return;
        }

        socket = new Socket();

        try {

            socket.connect(
                    new InetSocketAddress(ipServeur, portServeur),
                    5000
            );

            socket.setSoTimeout(15000);

            sortie = new ObjectOutputStream(socket.getOutputStream());
            sortie.flush();

            entree = new ObjectInputStream(socket.getInputStream());

        } catch (IOException e) {

            fermerApresErreur(e);
            throw e;
        }
    }

    // Authentification et handshake
    public synchronized boolean login(String nom, String prenom, String numeroClient, PrivateKey clePriveeClient) throws IOException {

        deconnecter();

        try {

            connecter();

            // 1. Envoyer le nom et le prénom
            String[] reponse = requeteInterne("LOGIN", nom, prenom);

            // 2. Récupérer le sel
            byte[] sel = Base64.getDecoder().decode(reponse[0]);

            // 3. Calculer le digest salé
            MessageDigest md = MessageDigest.getInstance("SHA-256", "BC");

            md.update(numeroClient.getBytes(StandardCharsets.UTF_8));
            md.update(sel);

            byte[] digest = md.digest();

            // 4. Envoyer le digest
            String[] reponseDigest = requeteInterne("LOGIN_DIGEST", Base64.getEncoder().encodeToString(digest));

            // 5. Récupérer la clé de session chiffrée
            byte[] cleCryptee = Base64.getDecoder().decode(reponseDigest[0]);

            // 6. Déchiffrement RSA
            Cipher cipher = Cipher.getInstance(
                    "RSA/ECB/PKCS1Padding", "BC"
            );

            cipher.init(Cipher.DECRYPT_MODE, clePriveeClient);

            byte[] cleDecryptee = cipher.doFinal(cleCryptee);

            // 7. Reconstruction de la clé AES
            if (cleDecryptee.length != 16) {
                throw new IOException("Clé AES invalide");
            }

            cleSession = new SecretKeySpec(cleDecryptee, "AES");

            return true;

        } catch (GeneralSecurityException | RuntimeException e) {

            IOException erreur =
                    new IOException("Erreur cryptographique durant le login", e);

            fermerApresErreur(erreur);
            throw erreur;

        } catch (IOException e) {

            fermerApresErreur(e);
            throw e;
        }
    }

    // Requêtes après authentification
    public synchronized String[] requete(
            String nom, String... params) throws IOException {

        if (cleSession == null) {
            throw new ClientException("Client non authentifié");
        }

        switch (nom) {

            case "SELECT_BOOK":
            case "GET_CADDY":
                return requeteInterne(nom, params);

            case "ADD_CADDY_ITEM":
            case "DEL_CADDY_ITEM":
            case "CANCEL_CADDY":
            case "PAY_CADDY":
                throw new ClientException("Protection cryptographique pas encore implémentée");

            default:
                throw new ClientException("Commande inconnue : " + nom);
        }
    }

    // Traitement classique d'une requête
    private String[] requeteInterne(
            String nom, String... params) throws IOException {

        String[] champs = echanger(construire(nom, params)).getChamps();

        if (champs == null || champs.length < 2 || !nom.equals(champs[0])) {

            throw new ClientException("Réponse inattendue du serveur pour " + nom);
        }

        if ("ko".equals(champs[1])) {

            throw new ClientException(champs.length > 2 ? champs[2] : "Erreur inconnue");
        }

        if (!"ok".equals(champs[1])) {

            throw new ClientException("Statut inconnu dans la réponse à " + nom);
        }

        return Arrays.copyOfRange(champs, 2, champs.length);
    }

    // Envoi et réception sur la socket existante
    private Reponse echanger(String[] champs) throws IOException {

        if (socket == null || socket.isClosed()) {
            throw new IOException("Client non connecté au serveur");
        }

        try {

            sortie.writeObject(new Requete(champs));
            sortie.flush();

            Object recu = entree.readObject();

            if (!(recu instanceof Reponse)) {
                throw new IOException("Réponse invalide du serveur");
            }

            return (Reponse) recu;

        } catch (ClassNotFoundException e) {

            IOException erreur = new IOException("Réponse invalide du serveur", e);

            fermerApresErreur(erreur);
            throw erreur;

        } catch (IOException e) {

            fermerApresErreur(e);
            throw e;
        }
    }

    // Construction du tableau de paramètres
    private String[] construire(
            String nom, String... params) throws IOException {

        String[] champs = new String[params.length + 1];

        champs[0] = nom;

        for (int i = 0; i < params.length; i++) {

            if (params[i] == null) {

                throw new ClientException(
                        "Champ manquant dans la requête " + nom
                );
            }

            champs[i + 1] = params[i];
        }

        return champs;
    }

    // Déconnexion
    public synchronized void deconnecter() throws IOException {

        try {

            if (socket != null) {
                socket.close();
            }

        } finally {

            socket = null;
            entree = null;
            sortie = null;
            cleSession = null;
        }
    }

    private void fermerApresErreur(IOException erreur) {

        try {
            deconnecter();
        } catch (IOException e) {
            erreur.addSuppressed(e);
        }
    }

    public synchronized boolean estConnecte() {

        return socket != null
                && !socket.isClosed()
                && cleSession != null;
    }
}
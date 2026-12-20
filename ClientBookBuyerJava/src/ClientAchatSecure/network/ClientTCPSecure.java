package ClientAchatSecure.network;

import ClientAchat.network.ClientException;
import ClientAchatSecure.protocol.ReponseSecure;
import ClientAchatSecure.protocol.RequeteSecure;
import Cryptographie.MyCrypto;

import javax.crypto.SecretKey;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import java.io.*;
import java.security.PrivateKey;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;

import java.net.InetSocketAddress;
import java.net.Socket;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;

public class ClientTCPSecure {

    private final String ipServeur;
    private final int portServeur;

    private PrivateKey clePriveeClient;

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

            // 1. Envoi du nom et du prénom
            RequeteSecure requete = new RequeteSecure(
                    new String[]{"LOGIN", nom, prenom},
                    null,
                    null
            );

            ReponseSecure reponse = echanger(requete);

            verifierReponse("LOGIN", reponse);

            // Récupération du sel
            byte[] sel = reponse.getData();

            if (sel == null || sel.length == 0) {
                throw new IOException("Sel manquant");
            }

            // Calcul du digest salé
            byte[] digest = MyCrypto.digestSale(numeroClient, sel);

            // Envoi du digest
            RequeteSecure requeteDigest = new RequeteSecure(
                    new String[]{"LOGIN"},
                    digest,
                    null
            );

            ReponseSecure reponseDigest = echanger(requeteDigest);

            verifierReponse("LOGIN", reponseDigest);

            // Récupération de la clé chiffrée
            byte[] cleCryptee = reponseDigest.getData();

            if (cleCryptee == null) {
                throw new IOException("Clé de session manquante");
            }

            // Déchiffrement RSA
            byte[] cleDecryptee = MyCrypto.DecryptAsymRSA(clePriveeClient, cleCryptee);

            // Reconstruction de la clé AES
            if (cleDecryptee.length != 16) {
                throw new IOException("Clé AES invalide");
            }

            cleSession = MyCrypto.cleSessionDepuisBytes(cleDecryptee);

            this.clePriveeClient = clePriveeClient;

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
                return requeteCaddyItem(nom, params);

            case "CANCEL_CADDY":
                return requeteCancelCaddy(params);

            case "PAY_CADDY":
                return requetePayCaddy(params);

            default:
                throw new ClientException("Commande inconnue : " + nom);
        }
    }

    // Traitement classique d'une requête
    private String[] requeteInterne(String nom, String... params) throws IOException {

        ReponseSecure reponse = echanger(construire(nom, params));

        verifierReponse(nom, reponse);

        String[] champs = reponse.getChamps();

        return Arrays.copyOfRange(champs, 2, champs.length);
    }

    private String[] requeteCaddyItem(String nom, String... params) throws IOException {

        if (params.length != 2) {
            throw new ClientException("Paramètres insuffisants ou invalides");
        }

        try {
            int bookId = Integer.parseInt(params[0]);
            int quantite = Integer.parseInt(params[1]);

            if (bookId <= 0 || quantite <= 0) {
                throw new ClientException("Livre ou quantité invalide");
            }

            // Conversion des deux entiers en octets
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);

            dos.writeInt(bookId);
            dos.writeInt(quantite);

            // Chiffrement AES
            byte[] dataCryptee = MyCrypto.CryptSymAES(cleSession, baos.toByteArray());

            // Construction et envoi de la requête
            RequeteSecure requete = new RequeteSecure(new String[]{nom}, dataCryptee, null);
            ReponseSecure reponse = echanger(requete);

            verifierReponse(nom, reponse);

            return Arrays.copyOfRange(reponse.getChamps(), 2, reponse.getChamps().length);

        } catch (NumberFormatException e) {
            throw new ClientException("Identifiant ou quantité invalide");

        } catch (GeneralSecurityException e) {
            throw new IOException("Erreur de chiffrement AES", e);
        }
    }

    private String[] requeteCancelCaddy(String... params) throws IOException {
        if (params.length != 1) {
            throw new ClientException("Paramètres insuffisants ou invalides");
        }

        try {
            String clientId = params[0];

            byte[] donnees = MyCrypto.donneesASigner("CANCEL_CADDY", clientId, null);

            byte[] signature = MyCrypto.signer(clePriveeClient, donnees);

            RequeteSecure requete = new RequeteSecure(new String[]{"CANCEL_CADDY", clientId}, null, signature);

            ReponseSecure reponse = echanger(requete);

            return traiterReponseHmac("CANCEL_CADDY", reponse);

        } catch (GeneralSecurityException e) {
            throw new IOException("Erreur lors de la signature", e);
        }
    }

    private String[] requetePayCaddy(String... params) throws IOException {
        if (params.length != 3) {
            throw new ClientException("Paramètres insuffisants ou invalides");
        }

        try {
            String clientId = params[0];
            String numeroVisa = params[1];
            String titulaire = params[2];

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);

            dos.writeUTF(numeroVisa);
            dos.writeUTF(titulaire);

            byte[] donneesClaires = baos.toByteArray();

            // Signature des données
            byte[] donneesASigner = MyCrypto.donneesASigner("PAY_CADDY", clientId, donneesClaires);
            byte[] signature = MyCrypto.signer(clePriveeClient, donneesASigner);

            // Chiffrement AES des informations bancaires
            byte[] donneesChiffrees = MyCrypto.CryptSymAES(cleSession, donneesClaires);

            RequeteSecure requete = new RequeteSecure(new String[]{"PAY_CADDY", clientId}, donneesChiffrees, signature);

            ReponseSecure reponse = echanger(requete);

            return traiterReponseHmac("PAY_CADDY", reponse);

        } catch (GeneralSecurityException e) {
            throw new IOException("Erreur cryptographique lors du paiement", e);
        }
    }

    private String[] traiterReponseHmac(String nom, ReponseSecure reponse) throws IOException, GeneralSecurityException {
        String[] champs = reponse.getChamps();

        if (champs == null || champs.length < 2) {
            throw new ClientException("Réponse invalide");
        }

        byte[] donnees = MyCrypto.donneesReponse(champs);

        if (!MyCrypto.verifierHmac(cleSession, donnees, reponse.getHmac())) {
            throw new ClientException("HMAC invalide");
        }

        verifierReponse(nom, reponse);

        return Arrays.copyOfRange(champs, 2, champs.length);
    }

    // Envoi et réception sur la socket existante
    private ReponseSecure echanger(RequeteSecure requete)
            throws IOException {

        if (socket == null || socket.isClosed()) {
            throw new IOException("Client non connecté au serveur");
        }

        try {

            sortie.writeObject(requete);
            sortie.flush();

            Object recu = entree.readObject();

            if (!(recu instanceof ReponseSecure)) {
                throw new IOException("Réponse invalide du serveur");
            }

            return (ReponseSecure) recu;

        } catch (ClassNotFoundException e) {

            throw new IOException("Réponse invalide du serveur", e);
        }
    }

    // Construction du tableau de paramètres
    private RequeteSecure construire(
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

        return new RequeteSecure(champs, null, null);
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

    private void verifierReponse(String nom, ReponseSecure reponse)
            throws IOException {

        String[] champs = reponse.getChamps();

        if (champs == null || champs.length < 2
                || !nom.equals(champs[0])) {

            throw new ClientException(
                    "Réponse inattendue du serveur pour " + nom
            );
        }

        if ("ko".equals(champs[1])) {

            throw new ClientException(
                    champs.length > 2 ? champs[2] : "Erreur inconnue"
            );
        }

        if (!"ok".equals(champs[1])) {

            throw new ClientException(
                    "Statut inconnu dans la réponse à " + nom
            );
        }
    }
}
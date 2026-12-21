package ServeurAchat;

import ClientAchatSecure.dao.BookDAOSecure;
import ClientAchatSecure.dao.CaddyDAOSecure;
import ClientAchatSecure.dao.CaddyItemDAOSecure;
import ClientAchatSecure.dao.ClientDAOSecure;
import ClientAchatSecure.protocol.ReponseSecure;
import ClientAchatSecure.protocol.RequeteSecure;
import Cryptographie.MyCrypto;

import javax.crypto.SecretKey;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.sql.SQLException;

public class ThreadClientSecure extends Thread {

    private static final int ATTENTE_LOGIN = 0;
    private static final int SEL_ENVOYE = 1;
    private static final int AUTHENTIFIE = 2;

    private final Socket csocket;
    private final BookDAOSecure bookDAO;
    private final CaddyDAOSecure caddyDAO;
    private final CaddyItemDAOSecure caddyItemDAO;
    private final ClientDAOSecure clientDAO;
    private final PublicKey clePubliqueClient;

    private int etat = ATTENTE_LOGIN;
    private int clientId = -1;
    private String nom;
    private String prenom;
    private byte[] sel;
    private SecretKey cleSession;

    public ThreadClientSecure(Socket csocket, BookDAOSecure bookDAO, CaddyDAOSecure caddyDAO, CaddyItemDAOSecure caddyItemDAO,
                              ClientDAOSecure clientDAO, PublicKey clePubliqueClient) {
        super("TH Client Secure");
        this.csocket = csocket;
        this.bookDAO = bookDAO;
        this.caddyDAO = caddyDAO;
        this.caddyItemDAO = caddyItemDAO;
        this.clientDAO = clientDAO;
        this.clePubliqueClient = clePubliqueClient;
    }

    @Override
    public void run() {
        try (Socket s = csocket) {
            s.setSoTimeout(600000);

            ObjectOutputStream oos = new ObjectOutputStream(s.getOutputStream());
            oos.flush();
            ObjectInputStream ois = new ObjectInputStream(s.getInputStream());
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "ClientAchatSecure.protocol.*;java.lang.*;!*"));

            while (true) {
                Object recu = ois.readObject();
                if (!(recu instanceof RequeteSecure)) {
                    break;
                }
                ReponseSecure reponse = traiter((RequeteSecure) recu);
                oos.writeObject(reponse);
                oos.flush();
            }

        } catch (EOFException | SocketException e) {
            System.out.println("[" + getName() + "] Fin de connexion");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[" + getName() + "] Erreur : " + e.getMessage());
        }
    }

    private ReponseSecure traiter(RequeteSecure req) {
        String[] champs = req.getChamps();

        if (champs == null || champs.length == 0 || champs[0] == null) {
            return ko("ERREUR", "Requete invalide");
        }

        String commande = champs[0];
        System.out.println("[" + getName() + "] REQUETE SECURE : " + commande);

        try {
            if (commande.equals("LOGIN")) {
                return login(req);
            }

            if (etat != AUTHENTIFIE) {
                return ko(commande, "Non authentifie");
            }

            switch (commande) {
                case "SELECT_BOOK":
                    return simple(bookDAO.gererSelectBook(champs));

                case "GET_CADDY":
                    return simple(caddyDAO.gererGetCaddy(new String[]{"GET_CADDY", String.valueOf(clientId)}));

                case "ADD_CADDY_ITEM":
                    return addDelCaddyItem(req, true);

                case "DEL_CADDY_ITEM":
                    return addDelCaddyItem(req, false);

                case "CANCEL_CADDY":
                    return cancelCaddy(req);

                case "PAY_CADDY":
                    return payCaddy(req);

                default:
                    return ko(commande, "Commande inconnue");
            }

        } catch (GeneralSecurityException | IOException | SQLException | RuntimeException e) {
            System.err.println("[" + getName() + "] " + commande + " : " + e);
            return ko(commande, "Erreur de traitement");
        }
    }

    private ReponseSecure login(RequeteSecure req) throws GeneralSecurityException, IOException {
        String[] champs = req.getChamps();

        if (req.getData() == null) {
            if (champs.length < 3) {
                return ko("LOGIN", "Parametres insuffisants");
            }

            String retour = clientDAO.rechercherClient(champs[1], champs[2]);
            if (!retour.startsWith("CLIENT#ok#")) {
                etat = ATTENTE_LOGIN;
                return ko("LOGIN", "Client inconnu");
            }

            nom = champs[1];
            prenom = champs[2];
            clientId = Integer.parseInt(retour.split("#", -1)[2]);
            sel = MyCrypto.creerSel();
            etat = SEL_ENVOYE;
            return new ReponseSecure(new String[]{"LOGIN", "ok"}, sel, null);
        }

        if (etat != SEL_ENVOYE) {
            return ko("LOGIN", "Sequence de login invalide");
        }

        byte[] digestLocal = MyCrypto.digestSale(String.valueOf(clientId), sel);
        if (!MyCrypto.digestsIdentiques(req.getData(), digestLocal)) {
            etat = ATTENTE_LOGIN;
            clientId = -1;
            sel = null;
            return ko("LOGIN", "Identification refusee");
        }

        if (!clientDAO.verifierClient(nom, prenom, clientId)) {
            etat = ATTENTE_LOGIN;
            clientId = -1;
            sel = null;
            return ko("LOGIN", "Identification refusee");
        }

        cleSession = MyCrypto.genererCleSession();
        byte[] cleCryptee = MyCrypto.CryptAsymRSA(clePubliqueClient, cleSession.getEncoded());
        etat = AUTHENTIFIE;
        return new ReponseSecure(new String[]{"LOGIN", "ok", String.valueOf(clientId)}, cleCryptee, null);
    }

    private ReponseSecure addDelCaddyItem(RequeteSecure req, boolean ajout) throws GeneralSecurityException, IOException, SQLException {
        String commande = ajout ? "ADD_CADDY_ITEM" : "DEL_CADDY_ITEM";

        byte[] clair = MyCrypto.DecryptSymAES(cleSession, req.getData());
        DataInputStream dis = new DataInputStream(new ByteArrayInputStream(clair));
        int idLivre = dis.readInt();
        int quantite = dis.readInt();

        String[] champsDAO = {commande, String.valueOf(clientId), String.valueOf(idLivre), String.valueOf(quantite)};

        if (ajout) {
            return simple(caddyItemDAO.gererAddCaddyItem(champsDAO));
        }
        return simple(caddyItemDAO.gererDelCaddyItem(champsDAO));
    }

    private ReponseSecure cancelCaddy(RequeteSecure req) throws GeneralSecurityException, IOException {
        String[] champs = req.getChamps();

        if (champs.length < 2 || !champs[1].equals(String.valueOf(clientId))) {
            return avecHmac(new String[]{"CANCEL_CADDY", "ko", "Client invalide"});
        }

        byte[] aSigner = MyCrypto.donneesASigner("CANCEL_CADDY", champs[1], null);
        if (!MyCrypto.verifierSignature(clePubliqueClient, aSigner, req.getSignature())) {
            return avecHmac(new String[]{"CANCEL_CADDY", "ko", "Signature invalide"});
        }

        String[] reponse = caddyDAO.gererCancelCaddy(new String[]{"CANCEL_CADDY", String.valueOf(clientId)}).split("#", -1);
        return avecHmac(reponse);
    }

    private ReponseSecure payCaddy(RequeteSecure req) throws GeneralSecurityException, IOException {
        String[] champs = req.getChamps();

        if (champs.length < 2 || !champs[1].equals(String.valueOf(clientId))) {
            return avecHmac(new String[]{"PAY_CADDY", "ko", "Client invalide"});
        }

        byte[] clair = MyCrypto.DecryptSymAES(cleSession, req.getData());

        byte[] aSigner = MyCrypto.donneesASigner("PAY_CADDY", champs[1], clair);
        if (!MyCrypto.verifierSignature(clePubliqueClient, aSigner, req.getSignature())) {
            return avecHmac(new String[]{"PAY_CADDY", "ko", "Signature invalide"});
        }

        DataInputStream dis = new DataInputStream(new ByteArrayInputStream(clair));
        String numeroVisa = dis.readUTF();
        String titulaire = dis.readUTF();

        if (!numeroVisa.matches("\\d{16}") || titulaire.trim().isEmpty()) {
            return avecHmac(new String[]{"PAY_CADDY", "ko", "Carte VISA invalide"});
        }

        String[] reponse = caddyDAO.gererPayCaddy(new String[]{"PAY_CADDY", String.valueOf(clientId)}).split("#", -1);
        return avecHmac(reponse);
    }

    private ReponseSecure simple(String reponseDAO) {
        return new ReponseSecure(reponseDAO.split("#", -1), null, null);
    }

    private ReponseSecure avecHmac(String[] champs) throws GeneralSecurityException {
        return new ReponseSecure(champs, null, MyCrypto.hmac(cleSession, MyCrypto.donneesReponse(champs)));
    }

    private ReponseSecure ko(String commande, String message) {
        return new ReponseSecure(new String[]{commande, "ko", message}, null, null);
    }
}
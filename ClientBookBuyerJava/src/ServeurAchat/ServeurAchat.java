package ServeurAchat;

import ClientAchat.dao.BookDAO;
import ClientAchat.dao.CaddyDAO;
import ClientAchat.dao.CaddyItemDAO;
import ClientAchat.dao.ClientDAO;
import ClientAchat.dao.ConnectDB;
import ClientAchatSecure.dao.BookDAOSecure;
import ClientAchatSecure.dao.CaddyDAOSecure;
import ClientAchatSecure.dao.CaddyItemDAOSecure;
import ClientAchatSecure.dao.ClientDAOSecure;
import ClientAchat.viewmodel.GUI.JDialogServeur;
import Cryptographie.MyCrypto;

import javax.swing.*;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.PublicKey;
import java.sql.SQLException;
import java.util.Properties;

public class ServeurAchat {

    public static void main(String[] args) {
        System.out.println("(SERVEUR ACHAT) Démarrage");

        final String[] ip = {null};

        try {
            SwingUtilities.invokeAndWait(() -> {
                JDialogServeur dialog = new JDialogServeur(null);
                dialog.setVisible(true);
                ip[0] = dialog.getIp();
            });
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        if (ip[0] == null) {
            System.out.println("(SERVEUR ACHAT) Aucun serveur sélectionné");
            return;
        }

        Properties config = new Properties();

        try (FileInputStream fichier =
                     new FileInputStream("config.properties")) {
            config.load(fichier);
        } catch (IOException e) {
            System.err.println("(SERVEUR ACHAT) Erreur : " + e.getMessage());
            return;
        }

        config.setProperty("DB_HOST", ip[0]);

        try (FileOutputStream fichier =
                     new FileOutputStream("config.properties")) {
            config.store(fichier, "Configuration Serveur Achat");
        } catch (IOException e) {
            System.err.println("(SERVEUR ACHAT) Erreur sauvegarde : " + e.getMessage());
            return;
        }

        System.out.println("(SERVEUR ACHAT) IP MySQL : " + ip[0]);

        int port;
        int nbThreads;
        try {
            port = Integer.parseInt(config.getProperty("PORT_PAYMENT").trim());
            nbThreads = Integer.parseInt(config.getProperty("NB_THREADS").trim());
        } catch (NumberFormatException | NullPointerException e) {
            System.err.println("(SERVEUR ACHAT) PORT_PAYMENT ou NB_THREADS manquant / invalide dans config.properties");
            return;
        }

        ConnectDB.init(config);
        try {
            ConnectDB.getConnection();
        } catch (SQLException e) {
            System.err.println("(SERVEUR ACHAT) Connexion à la base impossible : " + e.getMessage());
            return;
        }
        System.out.println("(SERVEUR ACHAT) Connecté à la base de données");

        Runtime.getRuntime().addShutdownHook(new Thread() {
            @Override
            public void run() {
                System.out.println("(SERVEUR ACHAT) Arrêt : fermeture de la base de données");
                ConnectDB.close();
            }
        });

        BookDAO bookDAO = new BookDAO();
        CaddyDAO caddyDAO = new CaddyDAO();
        CaddyItemDAO caddyItemDAO = new CaddyItemDAO();
        ClientDAO clientDAO = new ClientDAO();

        String portSecureTexte = config.getProperty("PORT_PAYMENT_SECURE");
        if (portSecureTexte != null) {
            try {
                int portSecure = Integer.parseInt(portSecureTexte.trim());
                PublicKey clePubliqueClient = MyCrypto.RecupereClePubliqueClient();
                new ThreadServeurSecure(portSecure, new BookDAOSecure(), new CaddyDAOSecure(), new CaddyItemDAOSecure(), new ClientDAOSecure(), clePubliqueClient).start();
            } catch (NumberFormatException e) {
                System.err.println("(SERVEUR ACHAT) PORT_PAYMENT_SECURE invalide");
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("(SERVEUR ACHAT) Serveur sécurisé non démarré : " + e.getMessage());
            }
        }

        FileAttente file = new FileAttente();

        for (int i = 0; i < nbThreads; i++) {
            ThreadWorker worker = new ThreadWorker("Worker-" + (i + 1), file, bookDAO, caddyDAO, caddyItemDAO, clientDAO);
            worker.setDaemon(true);
            worker.start();
        }

        try (ServerSocket serveur = new ServerSocket(port)) {
            System.out.println("(SERVEUR ACHAT) En attente de requêtes sur le port " + port
                    + " (" + nbThreads + " threads)");

            while (true) {
                Socket socket = serveur.accept();
                file.ajouter(socket);
            }
        } catch (IOException e) {
            System.err.println("(SERVEUR ACHAT) Erreur serveur : " + e.getMessage());
        }
    }
}
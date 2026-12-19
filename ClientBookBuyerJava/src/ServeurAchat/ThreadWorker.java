package ServeurAchat;

import ClientAchat.dao.BookDAO;
import ClientAchat.dao.CaddyDAO;
import ClientAchat.dao.CaddyItemDAO;
import ClientAchat.dao.ClientDAO;
import ClientAchat.protocol.Reponse;
import ClientAchat.protocol.Requete;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;

public class ThreadWorker extends Thread {

    private final FileAttente file;
    private final BookDAO bookDAO;
    private final CaddyDAO caddyDAO;
    private final CaddyItemDAO caddyItemDAO;
    private final ClientDAO clientDAO;

    public ThreadWorker(String nom, FileAttente file, BookDAO bookDAO, CaddyDAO caddyDAO,
                        CaddyItemDAO caddyItemDAO, ClientDAO clientDAO) {
        super(nom);
        this.file = file;
        this.bookDAO = bookDAO;
        this.caddyDAO = caddyDAO;
        this.caddyItemDAO = caddyItemDAO;
        this.clientDAO = clientDAO;
    }

    @Override
    public void run() {
        while (true) {
            Socket socket;

            try {
                socket = file.retirer();
            } catch (InterruptedException e) {
                return;
            }

            traiterRequete(socket);
        }
    }

    private void traiterRequete(Socket socket) {

        try (Socket s = socket) {

            ObjectOutputStream sortie = new ObjectOutputStream(s.getOutputStream());
            sortie.flush();

            ObjectInputStream entree = new ObjectInputStream(s.getInputStream());
            entree.setObjectInputFilter(ObjectInputFilter.Config.createFilter("ClientAchat.protocol.*;java.lang.*;!*"));

            Object recu = entree.readObject();

            if (!(recu instanceof Requete)) {
                return;
            }

            String[] champs = ((Requete) recu).getChamps();

            if (champs == null || champs.length == 0 || champs[0] == null) {
                return;
            }

            System.out.println("[" + getName() + "] REQUETE RECUE : " + champs[0]);

            String reponse = dispatcher(champs);

            sortie.writeObject(new Reponse(reponse.split("#", -1)));
            sortie.flush();

        } catch (IOException | ClassNotFoundException e) {
            System.err.println("[" + getName() + "] Erreur : " + e.getMessage());
        }
    }

    private String dispatcher(String[] champs) {

        String commande = champs[0];

        try {
            if (commande.equals("CLIENT")) {
                return clientDAO.gererClient(champs);

            } else if (commande.equals("SELECT_BOOK")) {
                return bookDAO.gererSelectBook(champs);

            } else if (commande.equals("ADD_CADDY_ITEM")) {
                return caddyItemDAO.gererAddCaddyItem(champs);

            } else if (commande.equals("GET_CADDY")) {
                return caddyDAO.gererGetCaddy(champs);

            } else if (commande.equals("DEL_CADDY_ITEM")) {
                return caddyItemDAO.gererDelCaddyItem(champs);

            } else if (commande.equals("CANCEL_CADDY")) {
                return caddyDAO.gererCancelCaddy(champs);

            } else if (commande.equals("PAY_CADDY")) {
                return caddyDAO.gererPayCaddy(champs);

            } else if (commande.equals("CLEAR_CADDY")) {
                return caddyDAO.gererClearCaddy(champs);
            }

            return commande + "#ko#Commande inconnue";

        } catch (SQLException e) {
            e.printStackTrace();
            return commande + "#ko#" + e.getMessage();
        }
    }
}
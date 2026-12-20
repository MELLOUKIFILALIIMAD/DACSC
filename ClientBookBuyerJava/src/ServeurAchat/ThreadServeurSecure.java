package ServeurAchat;

import ClientAchat.dao.BookDAO;
import ClientAchat.dao.CaddyDAO;
import ClientAchat.dao.CaddyItemDAO;
import ClientAchat.dao.ClientDAO;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.PublicKey;

public class ThreadServeurSecure extends Thread {

    private final int port;
    private final BookDAO bookDAO;
    private final CaddyDAO caddyDAO;
    private final CaddyItemDAO caddyItemDAO;
    private final ClientDAO clientDAO;
    private final PublicKey clePubliqueClient;
    private final ServerSocket ssocket;

    public ThreadServeurSecure(int port, BookDAO bookDAO, CaddyDAO caddyDAO, CaddyItemDAO caddyItemDAO,
                               ClientDAO clientDAO, PublicKey clePubliqueClient) throws IOException {
        super("TH Serveur Secure (port=" + port + ")");
        this.port = port;
        this.bookDAO = bookDAO;
        this.caddyDAO = caddyDAO;
        this.caddyItemDAO = caddyItemDAO;
        this.clientDAO = clientDAO;
        this.clePubliqueClient = clePubliqueClient;
        this.ssocket = new ServerSocket(port);
    }

    @Override
    public void run() {
        System.out.println("(SERVEUR ACHAT SECURE) En attente de connexions sur le port " + port);

        while (!this.isInterrupted()) {
            try {
                ssocket.setSoTimeout(2000);
                Socket csocket = ssocket.accept();
                System.out.println("(SERVEUR ACHAT SECURE) Connexion acceptee, creation du thread client");
                new ThreadClientSecure(csocket, bookDAO, caddyDAO, caddyItemDAO, clientDAO, clePubliqueClient).start();
            } catch (SocketTimeoutException e) {
            } catch (IOException e) {
                System.err.println("(SERVEUR ACHAT SECURE) Erreur I/O : " + e.getMessage());
            }
        }

        try {
            ssocket.close();
        } catch (IOException e) {
            System.err.println("(SERVEUR ACHAT SECURE) Erreur fermeture : " + e.getMessage());
        }
    }
}
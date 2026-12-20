package ServeurAchat;

import ClientAchatSecure.dao.BookDAOSecure;
import ClientAchatSecure.dao.CaddyDAOSecure;
import ClientAchatSecure.dao.CaddyItemDAOSecure;
import ClientAchatSecure.dao.ClientDAOSecure;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.PublicKey;

public class ThreadServeurSecure extends Thread {

    private final int port;
    private final BookDAOSecure bookDAO;
    private final CaddyDAOSecure caddyDAO;
    private final CaddyItemDAOSecure caddyItemDAO;
    private final ClientDAOSecure clientDAO;
    private final PublicKey clePubliqueClient;
    private final ServerSocket ssocket;

    public ThreadServeurSecure(int port, BookDAOSecure bookDAO, CaddyDAOSecure caddyDAO, CaddyItemDAOSecure caddyItemDAO,
                               ClientDAOSecure clientDAO, PublicKey clePubliqueClient) throws IOException {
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
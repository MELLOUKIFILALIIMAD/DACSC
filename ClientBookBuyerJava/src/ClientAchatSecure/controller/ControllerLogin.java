package ClientAchatSecure.controller;

import ClientAchat.controller.ControllerActions;
import ClientAchat.entity.Client;
import ClientAchatSecure.network.ClientTCPSecure;
import ClientAchatSecure.viewmodel.GUI.ClientAchatSecureGUI;
import Cryptographie.MyCrypto;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.security.PrivateKey;

public class ControllerLogin implements ActionListener {

    private final ClientTCPSecure clientTCP;
    private final ClientAchatSecureGUI client;
    private final ControllerBaseSecure controllerBase;

    public ControllerLogin(ClientTCPSecure clientTCP, ClientAchatSecureGUI client, ControllerBaseSecure controllerBase) {

        this.clientTCP = clientTCP;
        this.client = client;
        this.controllerBase = controllerBase;

        this.client.setControllerLoginS(this);
    }

    public boolean connecter(String nom, String prenom, String numeroClient) throws IOException {
        try {

            PrivateKey clePriveeClient =
                    MyCrypto.RecupereClePriveeClient();

            return clientTCP.login(
                    nom, prenom, numeroClient, clePriveeClient
            );

        } catch (ClassNotFoundException e) {

            throw new IOException("Impossible de récupérer la clé privée", e);
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {

        String action = e.getActionCommand();

        if (action.equals(ControllerActions.Login)) {

            String[] resultat = client.promptForLogin();

            if (resultat == null || resultat.length < 3) {
                return;
            }

            String nom = resultat[0];
            String prenom = resultat[1];
            String numeroClient = resultat[2];

            try {

                if (connecter(nom, prenom, numeroClient)) {
                    Client loggedInClient = new Client();

                    loggedInClient.setId(Integer.parseInt(numeroClient));
                    loggedInClient.setName(nom);
                    loggedInClient.setFirstName(prenom);
                    loggedInClient.setAddress("");

                    controllerBase.setLoggedInClient(loggedInClient);

                    client.setEnabled(true);
                    client.setTitle("Client Achat - Session sécurisée");

                    controllerBase.actualiserPanier();
                    controllerBase.actualiserResultats();

                    JOptionPane.showMessageDialog(client, "Connexion réussie !");

                }

            } catch (IOException ex) {

                JOptionPane.showMessageDialog(client, "Erreur de connexion : " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }

        if (action.equals(ControllerActions.Logout)) {

            try {

                clientTCP.deconnecter();

            } catch (IOException ex) {

                ex.printStackTrace();

            } finally {

                client.setEnabled(false);
                client.setTitle("Client Achat sécurisé - Déconnecté");
            }
        }
    }
}
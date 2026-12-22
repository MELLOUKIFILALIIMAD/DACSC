package ClientAchatSecure.controller;

import ClientAchat.controller.ControllerActions;
import ClientAchat.controller.ControllerBase;
import ClientAchat.viewmodel.GUI.PanierSection;
import ClientAchatSecure.network.ClientTCPSecure;
import ClientAchatSecure.viewmodel.GUI.ClientAchatSecureGUI;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

public class ControllerPanierSecure implements ActionListener {
    private final ClientAchatSecureGUI clientAchat;
    private final ControllerBaseSecure controllerBase;
    private final PanierSection panierSection;
    ClientTCPSecure client;
    public ControllerPanierSecure(ClientAchatSecureGUI clientAchat, ControllerBaseSecure controllerBase, PanierSection panierSection, ClientTCPSecure client) {
        this.clientAchat = clientAchat;
        this.controllerBase = controllerBase;
        this.panierSection = panierSection;
        this.client = client;

        this.clientAchat.setControllerPanierS(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {

        String action = e.getActionCommand();

        if (action.equals(ControllerActions.ValiderPanier)) {

            String clientNumber = controllerBase.getClientNumber();

            if (clientNumber == null) {
                return;
            }

            JTextField prixTotal = panierSection.getPrixTotal();
            double montant = Double.parseDouble(prixTotal.getText().replace("€", "").replace(",", ".").trim());

            if (montant <= 0) {
                JOptionPane.showMessageDialog(clientAchat, "Votre panier est vide.");
                return;
            }

            String[] resultat = clientAchat.promptForPaiement(montant);

            if (resultat == null || resultat.length < 2) {
                return;
            }

            // Securité
            String cartevisa = resultat[0].replace(" ", "").replace("-", "").trim();
            String nom = resultat[1];


            try {
                client.requete("PAY_CADDY", clientNumber, cartevisa, nom);

                controllerBase.actualiserPanier();
                controllerBase.actualiserResultats();

                JOptionPane.showMessageDialog(clientAchat, "Paiement effectué avec succès !");

            } catch (IOException ex) {
                JOptionPane.showMessageDialog(clientAchat, "Erreur de paiement : " + ex.getMessage());
            }
        }
    }
}
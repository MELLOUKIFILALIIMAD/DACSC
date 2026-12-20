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

        if (action.equals(ControllerActions.ValiderPanier))
        {
            JTextField prixTotal = panierSection.getPrixTotal();
            double montant = Double.parseDouble(prixTotal.getText().replace("€", "").replace(",", ".").trim());
            String[] resultat = clientAchat.promptForPaiement(montant); // Le montant à adapter selon le total à payer, voir l'ancien client et faire une fonction getMontant

            if (resultat == null) return;
        }
    }
}
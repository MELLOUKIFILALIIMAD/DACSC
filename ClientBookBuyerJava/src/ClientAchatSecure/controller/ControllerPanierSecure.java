package ClientAchatSecure.controller;

import ClientAchat.controller.ControllerActions;
import ClientAchat.controller.ControllerBase;
import ClientAchat.viewmodel.GUI.PanierSection;
import ClientAchatSecure.network.ClientTCPSecure;
import ClientAchatSecure.viewmodel.GUI.ClientAchatSecureGUI;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

public class ControllerPanierSecure implements ActionListener {
    private final ClientAchatSecureGUI clientAchat;
    private final ControllerBaseSecure controllerBase;
    ClientTCPSecure client;
    public ControllerPanierSecure(ClientAchatSecureGUI clientAchat, ControllerBaseSecure controllerBase, ClientTCPSecure client) {
        this.clientAchat = clientAchat;
        this.controllerBase = controllerBase;
        this.client = client;

        this.clientAchat.setControllerPanierS(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {

        String action = e.getActionCommand();

        if (action.equals(ControllerActions.ValiderPanier))
        {
            String[] resultat = clientAchat.promptForPaiement(52.0); // Le montant à adapter selon le total à payer, voir l'ancien client et faire une fonction getMontant

            if (resultat == null) return;
        }
    }
}
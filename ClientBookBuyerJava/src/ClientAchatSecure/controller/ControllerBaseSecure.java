package ClientAchatSecure.controller;

import ClientAchat.controller.ControllerActions;
import ClientAchat.controller.ControllerBase;
import ClientAchat.viewmodel.GUI.BaseSection;
import ClientAchat.viewmodel.GUI.MainView;
import ClientAchat.viewmodel.GUI.PanierSection;
import ClientAchat.viewmodel.GUI.ResultatSection;
import ClientAchatSecure.network.ClientTCPSecure;
import ClientAchatSecure.viewmodel.GUI.ClientAchatSecureGUI;
import ClientAchat.entity.Client;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

public class ControllerBaseSecure implements ActionListener {
    private ClientAchatSecureGUI mainView;
    private ResultatSection resultatSection;
    private PanierSection panierSection;
    private BaseSection baseSection;
    private ClientTCPSecure client;

    private Client loggedInClient;

    private String dernierTitre = "";
    private String dernierAuteur = "";
    private String dernierSujet = "";
    private String dernierMinPrix = "0";
    private String dernierMaxPrix = "0";
    private String[] dernierPanier = new String[0];
    public ControllerBaseSecure(ClientAchatSecureGUI mainView, PanierSection panierSection, ResultatSection resultatSection, BaseSection baseSection, ClientTCPSecure client) {
        this.mainView = mainView;
        this.panierSection = panierSection;
        this.resultatSection = resultatSection;
        this.baseSection = baseSection;
        this.client = client;

        this.panierSection.setSuppressionLivre(this::supprimerLivreDuPanier);

        this.baseSection.setControllerBase(this);
    }

    public void run() {
        mainView.run();
    }

    public Client getLoggedInClient() {
        return loggedInClient;
    }

    public void setLoggedInClient(Client client) {
        this.loggedInClient = client;
    }

    public String getClientNumber() {

        if (loggedInClient == null) {
            return null;
        }

        return String.valueOf(loggedInClient.getId());
    }

    public void annulerSession() throws IOException {
        if (loggedInClient == null) {
            return;
        }

        client.requete("CANCEL_CADDY", getClientNumber());
        client.deconnecter();

        loggedInClient = null;
        dernierPanier = null;

        panierSection.annulerPanier();
        baseSection.viderChamps();
        resultatSection.clearTable();

        mainView.setEnabled(false);
        panierSection.setEnabled(false);
        baseSection.setEnabled(false);
        resultatSection.setEnabled(false);

        JOptionPane.showMessageDialog(
                mainView,
                "Session annulée avec succès.",
                "Déconnexion",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    public void actualiserPanier() {

        if (loggedInClient == null) return;

        try {

            String[] resultats = client.requete(
                    "GET_CADDY",
                    String.valueOf(loggedInClient.getId())
            );

            dernierPanier = resultats;

            panierSection.afficherPanier(resultats);

        } catch (Exception e) {

            e.printStackTrace();

            JOptionPane.showMessageDialog(
                    mainView,
                    "Erreur lors de la récupération du panier : " + e.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    public void actualiserResultats() {

        try {

            String[] resultats = client.requete(
                    "SELECT_BOOK",
                    dernierTitre,
                    dernierAuteur,
                    dernierSujet,
                    dernierMinPrix,
                    dernierMaxPrix
            );

            resultatSection.displayResults(resultats);

        } catch (IOException e) {

            JOptionPane.showMessageDialog(mainView, "Erreur lors de la recherche : " + e.getMessage());
        }
    }

    public void supprimerLivreDuPanier(String bookId, String quantite) {
        if (loggedInClient == null) {
            JOptionPane.showMessageDialog(mainView, "Vous devez être connecté.");
            return;
        }

        try {
            client.requete("DEL_CADDY_ITEM", bookId, quantite);

            actualiserPanier();
            actualiserResultats();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(mainView, "Erreur lors de la suppression : " + e.getMessage());
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String action = e.getActionCommand();

        if (action.equals(ControllerActions.Rechercher)) {

            dernierTitre = baseSection.getTitreText().getText().trim();
            dernierAuteur = baseSection.getAuteurText().getText().trim();
            dernierSujet = baseSection.getSujetText().getText().trim();

            dernierMinPrix =
                    baseSection.getMinPrixSpinner().getValue().toString();

            dernierMaxPrix =
                    baseSection.getMaxPrixSpinner().getValue().toString();

            actualiserResultats();
        }
    }
}

package ClientAchat.controller;

import ClientAchat.entity.Client;
import ClientAchat.network.ClientTCP;
import ClientAchat.viewmodel.GUI.BaseSection;
import ClientAchat.viewmodel.GUI.MainView;
import ClientAchat.viewmodel.GUI.PanierSection;
import ClientAchat.viewmodel.GUI.ResultatSection;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

public class ControllerBase implements ActionListener {

    private MainView mainView;
    private PanierSection panierSection;
    private ResultatSection resultatSection;
    private BaseSection baseSection;
    private ClientTCP clientTCP;
    private Client loggedInClient;

    // Mémoriser les derniers critères de recherche
    private String dernierTitre = "";
    private String dernierAuteur = "";
    private String dernierSujet = "";
    private String dernierMaxPrix = "999";
    private String dernierMinPrix = "0";
    private String[] dernierPanier = new String[0];

    public ControllerBase(MainView mainView, PanierSection panierSection,
                          ResultatSection resultatSection, BaseSection baseSection,
                          ClientTCP clientTCP) {

        this.mainView = mainView;
        this.panierSection = panierSection;
        this.resultatSection = resultatSection;
        this.baseSection = baseSection;
        this.clientTCP = clientTCP;

        this.mainView.setControllerBase(this);
        this.baseSection.setControllerBase(this);
        this.panierSection.setControllerBase(this);
        this.resultatSection.setControllerBase(this);
    }

    public void run() {
        mainView.run();
    }

    @Override
    public void actionPerformed(ActionEvent e) {

        String action = e.getActionCommand();

        if (action.equals(ControllerActions.Login)) {

            String[] u = mainView.promptForConnect();

            if (u == null) return;
            if (u.length < 2) return;
            if (u[0].trim().isEmpty()) return;
            if (u[1].trim().isEmpty()) return;

            String nom = u[0].trim();
            String prenom = u[1].trim();

            try {

                String[] reponse = clientTCP.requete(
                        "CLIENT", nom, prenom, "false"
                );

                loggedInClient = new Client();
                loggedInClient.setId(Integer.parseInt(reponse[0]));
                loggedInClient.setName(nom);
                loggedInClient.setFirstName(prenom);
                loggedInClient.setAddress("");

                mainView.setEnabled(true);
                panierSection.setEnabled(true);
                baseSection.setEnabled(true);
                resultatSection.setEnabled(true);

                actualiserPanier();
                actualiserResultats();

                JOptionPane.showMessageDialog(
                        mainView,
                        "Connecté avec succès ! ID client : "
                                + loggedInClient.getId(),
                        "Succès",
                        JOptionPane.INFORMATION_MESSAGE
                );

            } catch (Exception ex) {

                JOptionPane.showMessageDialog(
                        mainView,
                        "Erreur lors de la connexion : " + ex.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }

        if (action.equals(ControllerActions.AjouterUser)) {

            String[] u = mainView.promptForConnect();

            if (u == null) return;
            if (u.length < 2) return;
            if (u[0].trim().isEmpty()) return;
            if (u[1].trim().isEmpty()) return;

            String nom = u[0].trim();
            String prenom = u[1].trim();

            try {

                String[] reponse = clientTCP.requete("CLIENT", nom, prenom, "true");

                JOptionPane.showMessageDialog(mainView, "Compte créé avec succès !\n"  + "Numéro de client : "
                        + reponse[0],  "Création du compte", JOptionPane.INFORMATION_MESSAGE);

            } catch (Exception ex) {

                JOptionPane.showMessageDialog(mainView, "Erreur lors de la création : "
                                + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }

        if (action.equals(ControllerActions.Logout)) {
            loggedInClient = null;

            mainView.setEnabled(false);
            panierSection.setEnabled(false);
            baseSection.setEnabled(false);
            resultatSection.setEnabled(false);

            baseSection.viderChamps();

            panierSection.afficherPanier(new String[]{"0"});

            resultatSection.clearTable();
        }

        if (action.equals(ControllerActions.Rechercher)) {

            String titre = baseSection.getTitreText().getText().trim();
            String auteur = baseSection.getAuteurText().getText().trim();
            String sujet = baseSection.getSujetText().getText().trim();
            String maxPrix = baseSection.getMaxPrixSpinner().getValue().toString();
            String minPrix = baseSection.getMinPrixSpinner().getValue().toString();

            // Mémoriser les critères de recherche
            dernierTitre = titre;
            dernierAuteur = auteur;
            dernierSujet = sujet;
            dernierMaxPrix = maxPrix;
            dernierMinPrix = minPrix;

            try {

                String[] resultats = clientTCP.requete(
                        "SELECT_BOOK",
                        titre,
                        auteur,
                        sujet,
                        minPrix,
                        maxPrix
                );

                resultatSection.displayResults(resultats);

            } catch (Exception ex) {

                ex.printStackTrace();

                JOptionPane.showMessageDialog(
                        mainView,
                        "Erreur lors de la recherche : " + ex.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    public Client getLoggedInClient() {
        return loggedInClient;
    }

    public String getClientNumber() {

        if (loggedInClient == null) {
            return null;
        }

        return String.valueOf(loggedInClient.getId());
    }

    public void actualiserPanier() {

        if (loggedInClient == null) return;

        try {

            String[] resultats = clientTCP.requete(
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

    // Actualiser les résultats et les stocks affichés
    public void actualiserResultats() {

        try {

            String[] resultats = clientTCP.requete(
                    "SELECT_BOOK",
                    dernierTitre,
                    dernierAuteur,
                    dernierSujet,
                    dernierMinPrix,
                    dernierMaxPrix
            );

            resultatSection.displayResults(resultats);

        } catch (Exception e) {

            e.printStackTrace();

            JOptionPane.showMessageDialog(
                    mainView,
                    "Erreur lors de l'actualisation des résultats : " + e.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    public void annulerSession() throws IOException {
        if (loggedInClient == null) {
            return;
        }

        clientTCP.requete("CLEAR_CADDY", String.valueOf(loggedInClient.getId()));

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
    public void supprimerLivreDuPanier(String bookId, String quantite) {

        if (loggedInClient == null) {
            JOptionPane.showMessageDialog(
                    null,
                    "Vous devez être connecté pour modifier le panier."
            );
            return;
        }

        try {

            clientTCP.requete(
                    "DEL_CADDY_ITEM",
                    getClientNumber(),
                    bookId,
                    quantite
            );

            actualiserPanier();
            actualiserResultats();

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    null,
                    "Erreur lors de la suppression du livre : " + e.getMessage()
            );
        }
    }
}
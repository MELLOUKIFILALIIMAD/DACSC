package ClientAchatSecure.viewmodel.GUI;

import ClientAchat.controller.ControllerActions;
import ClientAchat.viewmodel.GUI.MainView;
import ClientAchat.viewmodel.GUI.BaseSection;
import ClientAchat.viewmodel.GUI.PanierSection;
import ClientAchat.viewmodel.GUI.ResultatSection;
import ClientAchatSecure.controller.ControllerLogin;
import ClientAchatSecure.controller.ControllerPanierSecure;
import ClientAchatSecure.viewmodel.LoginSecureVM;
import ClientAchatSecure.viewmodel.PanierSecureVM;

import javax.swing.*;
import java.awt.event.ActionListener;

public class ClientAchatSecureGUI extends MainView implements PanierSecureVM, LoginSecureVM {
    PanierSection panierSection;
    BaseSection baseSection;
    ResultatSection resultatSection;
    JMenuBar menuBar;
    JMenuItem menuItemLoginS;
    JMenuItem menuItemLogoutS;
    private JButton buttonValider;

    public ClientAchatSecureGUI(BaseSection baseSection, PanierSection panierSection, ResultatSection resultatSection) {
        super(baseSection, panierSection, resultatSection);
        this.panierSection = panierSection;
        this.resultatSection = resultatSection;
        this.baseSection = baseSection;
        setTitle("Client Achat sécurisé - BSPPS");

        JMenuBar menuBar = new JMenuBar();
        JMenu menu = new JMenu("Session");

        menuItemLoginS = new JMenuItem(ControllerActions.Login);
        menuItemLogoutS = new JMenuItem(ControllerActions.Logout);

        menu.add(menuItemLoginS);
        menu.addSeparator();
        menu.add(menuItemLogoutS);

        menuBar.add(menu);

        setJMenuBar(menuBar);
    }

    public String[] promptForLogin() {

        LoginDialog dialog = new LoginDialog();

        dialog.setTitle("Connexion sécurisée");
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        return dialog.getResultat();
    }

    public String[] promptForPaiement(double montant) {

        PaiementDialog dialog = new PaiementDialog();

        dialog.setMontant(montant);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        return dialog.getResultat();
    }

    @Override
    public void setEnabled(boolean b) {

        menuItemLoginS.setEnabled(!b);
        menuItemLogoutS.setEnabled(b);
        panierSection.setEnabled(b);
        resultatSection.setEnabled(b);
        baseSection.setEnabled(b);
    }

    @Override
    public void setControllerLoginS(ControllerLogin controllerLogin) {

        menuItemLoginS.addActionListener((ActionListener) controllerLogin);
        menuItemLogoutS.addActionListener((ActionListener) controllerLogin);
    }

    @Override
    public void setControllerPanierS(ControllerPanierSecure panier) {
        panierSection.getValiderButton().addActionListener((ActionListener) panier);
    }
}
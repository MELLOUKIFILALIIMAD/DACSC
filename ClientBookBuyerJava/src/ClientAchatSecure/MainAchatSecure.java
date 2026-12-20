package ClientAchatSecure;

import ClientAchatSecure.controller.ControllerLogin;
import ClientAchatSecure.controller.ControllerPanierSecure;
import ClientAchatSecure.controller.ControllerResultatSecure;
import ClientAchatSecure.controller.ControllerBaseSecure;

import ClientAchatSecure.network.ClientTCPSecure;

import ClientAchat.viewmodel.GUI.BaseSection;
import ClientAchat.viewmodel.GUI.PanierSection;
import ClientAchat.viewmodel.GUI.ResultatSection;

import ClientAchatSecure.viewmodel.GUI.ClientAchatSecureGUI;

import javax.swing.*;
import com.formdev.flatlaf.FlatIntelliJLaf;

import java.security.PrivateKey;
import java.security.Security;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class MainAchatSecure {

    public static void main(String[] args) {

        FlatIntelliJLaf.setup();

        Security.addProvider(new BouncyCastleProvider());

        Properties props = new Properties();

        try (FileInputStream input =
                     new FileInputStream("config.properties")) {

            props.load(input);

        } catch (IOException e) {

            System.err.println("Impossible de charger la configuration");
            return;
        }

        String ip = props.getProperty("SERVER_IP", "localhost").trim();

        int port;

        try {

            port = Integer.parseInt(
                    props.getProperty("PORT_PAYMENT_SECURE").trim()
            );

        } catch (NumberFormatException | NullPointerException e) {

            JOptionPane.showMessageDialog(
                    null,
                    "PORT_PAYMENT_SECURE manquant ou invalide",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        final ClientTCPSecure client = new ClientTCPSecure(ip, port);

        SwingUtilities.invokeLater(new Runnable() {

            @Override
            public void run() {

                PanierSection panierSection = new PanierSection();
                ResultatSection resultatSection = new ResultatSection();
                BaseSection baseSection = new BaseSection();

                ClientAchatSecureGUI mainView = new ClientAchatSecureGUI(baseSection, panierSection, resultatSection);

                mainView.setTitle("Client Achat sécurisé");

                mainView.setEnabled(false);
                baseSection.setEnabled(false);
                panierSection.setEnabled(false);
                resultatSection.setEnabled(false);

                mainView.run();


                ControllerBaseSecure controllerBase = new ControllerBaseSecure(mainView, panierSection, resultatSection, baseSection, client);

                new ControllerLogin(client, mainView, controllerBase);

                new ControllerPanierSecure(mainView, controllerBase, panierSection ,client);

                new ControllerResultatSecure(resultatSection, controllerBase, client);

                controllerBase.run();
            }
        });
    }
}
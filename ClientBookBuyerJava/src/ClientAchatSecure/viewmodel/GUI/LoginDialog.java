package ClientAchatSecure.viewmodel.GUI;

import javax.swing.*;
import java.awt.event.*;

public class LoginDialog extends JDialog {
    private JPanel contentPane;
    private JButton buttonSeConnecter;
    private JButton buttonCancel;
    private JTextField textNom;
    private JTextField textPrenom;
    private JTextField textNumeroClient;
    private JLabel labelNom;
    private JLabel labelPrenom;
    private JLabel labelNumeroClient;

    private String[] resultat;

    public LoginDialog() {
        setContentPane(contentPane);
        setModal(true);
        getRootPane().setDefaultButton(buttonSeConnecter);

        labelNom.setText("Nom");
        labelPrenom.setText("Prenom");
        labelNumeroClient.setText("Numéro Client");

        buttonSeConnecter.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onOK();
            }
        });

        buttonCancel.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onCancel();
            }
        });

        // call onCancel() when cross is clicked
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                onCancel();
            }
        });

        // call onCancel() on ESCAPE
        contentPane.registerKeyboardAction(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onCancel();
            }
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
    }

    private void onOK() {

        String nom = textNom.getText().trim();
        String prenom = textPrenom.getText().trim();
        String numeroClient = textNumeroClient.getText().trim();

        if (nom.isEmpty() || prenom.isEmpty() || numeroClient.isEmpty()) {

            JOptionPane.showMessageDialog(this, "Veuillez remplir tous les champs.", "Erreur", JOptionPane.ERROR_MESSAGE);

            return;
        }

        resultat = new String[]{nom, prenom, numeroClient};

        dispose();
    }

    private void onCancel() {
        resultat = null;
        dispose();
    }

    public String[] getResultat() {
        return resultat;
    }

    public static void main(String[] args) {
        LoginDialog dialog = new LoginDialog();
        dialog.pack();
        dialog.setVisible(true);
        System.exit(0);
    }
}

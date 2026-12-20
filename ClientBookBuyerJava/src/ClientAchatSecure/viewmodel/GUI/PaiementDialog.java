package ClientAchatSecure.viewmodel.GUI;

import javax.swing.*;
import java.awt.event.*;

public class PaiementDialog extends JDialog {
    private JPanel contentPane;
    private JButton buttonPayer;
    private JButton buttonAnnuler;
    private JTextField textNom;
    private JPasswordField passwordCarte;
    private JTextField textMontant;
    private JLabel labelMontant;
    private JLabel labelNom;
    private JLabel labelCarte;

    private String[] resultat;

    public PaiementDialog() {
        setContentPane(contentPane);
        setModal(true);
        getRootPane().setDefaultButton(buttonPayer);

        setTitle("Paiement sécurisé");

        labelMontant.setText("Montant à payer");
        labelNom.setText("Nom du titulaire");
        labelCarte.setText("Numéro de carte VISA");

        textMontant.setEditable(false);

        buttonPayer.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                onOK();
            }
        });

        buttonAnnuler.addActionListener(new ActionListener() {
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

        String numeroCarte = new String(
                passwordCarte.getPassword()
        ).replace(" ", "").trim();

        if (nom.isEmpty() || numeroCarte.isEmpty()) {

            JOptionPane.showMessageDialog(this, "Veuillez remplir tous les champs.", "Erreur", JOptionPane.ERROR_MESSAGE);

            return;
        }

        if (!numeroCarte.matches("[0-9]{16}")) {

            JOptionPane.showMessageDialog(
                    this,
                    "Le numéro de carte doit contenir 16 chiffres.",
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        resultat = new String[]{numeroCarte, nom};

        passwordCarte.setText("");

        dispose();
    }

    private void onCancel() {
        resultat = null;
        passwordCarte.setText("");
        dispose();
    }

    public String[] getResultat() {
        return resultat;
    }

    public void setMontant(double montant) {
        textMontant.setText(String.format("%.2f €", montant));
    }

    public static void main(String[] args) {
        PaiementDialog dialog = new PaiementDialog();
        dialog.pack();
        dialog.setVisible(true);
        System.exit(0);
    }
}

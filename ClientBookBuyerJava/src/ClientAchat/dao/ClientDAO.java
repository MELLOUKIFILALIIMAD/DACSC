package ClientAchat.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ClientDAO {

    public String gererClient(String[] champs) {

        if (champs.length < 4) {
            return "CLIENT#ko#Parametres insuffisants";
        }

        String nom = champs[1];
        String prenom = champs[2];

        if (nom.trim().isEmpty() || prenom.trim().isEmpty()) {
            return "CLIENT#ko#Nom ou prenom invalide";
        }

        if (champs[3].equals("true")) {
            return creerClient(nom, prenom);
        }

        if (champs[3].equals("false")) {
            return rechercherClient(nom, prenom);
        }

        return "CLIENT#ko#Action invalide";
    }

    public String rechercherClient(String nom, String prenom) {

        String sql =
                "SELECT id FROM clients WHERE name = ? AND first_name = ?";

        synchronized (ConnectDB.LOCK) {

            try (PreparedStatement ps =
                         ConnectDB.getConnection().prepareStatement(sql)) {

                ps.setString(1, nom);
                ps.setString(2, prenom);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        return "CLIENT#ok#" + rs.getInt("id");
                    }

                    return "CLIENT#ko#Client inexistant";
                }

            } catch (SQLException e) {
                e.printStackTrace();
                return "CLIENT#ko#Erreur SQL";
            }
        }
    }

    public String creerClient(String nom, String prenom) {

        synchronized (ConnectDB.LOCK) {

            String resultat = rechercherClient(nom, prenom);

            if (resultat.startsWith("CLIENT#ok#")) {
                return "CLIENT#ko#Ce client existe deja";
            }

            if (!resultat.equals("CLIENT#ko#Client inexistant")) {
                return resultat;
            }

            String sql =
                    "INSERT INTO clients (name, first_name, address) "
                            + "VALUES (?, ?, ?)";

            try (PreparedStatement ps =
                         ConnectDB.getConnection().prepareStatement(
                                 sql,
                                 PreparedStatement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, nom);
                ps.setString(2, prenom);
                ps.setString(3, "");

                ps.executeUpdate();

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (rs.next()) {
                        return "CLIENT#ok#" + rs.getInt(1);
                    }
                }

            } catch (SQLException e) {
                e.printStackTrace();
                return "CLIENT#ko#Erreur SQL";
            }

            return "CLIENT#ko#Erreur interne";
        }
    }
}
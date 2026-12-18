package ClientAchat.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ClientDAO {

    public String gererClient(String[] champs) {

        if (champs.length < 3) {
            return "CLIENT#ko#Parametres insuffisants";
        }

        String nom = champs[1];
        String prenom = champs[2];

        String sql = "SELECT id FROM clients WHERE name = ? AND first_name = ?";

        synchronized (ConnectDB.LOCK) {

            try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(sql)) {

                ps.setString(1, nom);
                ps.setString(2, prenom);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        return "CLIENT#ok#" + rs.getInt("id");
                    }
                }

                String insertSql =
                        "INSERT INTO clients (name, first_name, address) VALUES (?, ?, ?)";

                try (PreparedStatement psInsert =
                             ConnectDB.getConnection().prepareStatement(
                                     insertSql,
                                     PreparedStatement.RETURN_GENERATED_KEYS)) {

                    psInsert.setString(1, nom);
                    psInsert.setString(2, prenom);
                    psInsert.setString(3, "");

                    psInsert.executeUpdate();

                    try (ResultSet rsKeys = psInsert.getGeneratedKeys()) {

                        if (rsKeys.next()) {
                            return "CLIENT#ok#" + rsKeys.getInt(1);
                        }
                    }
                }

            } catch (SQLException e) {
                e.printStackTrace();
                return "CLIENT#ko#" + e.getMessage();
            }
        }

        return "CLIENT#ko#Erreur interne";
    }

}
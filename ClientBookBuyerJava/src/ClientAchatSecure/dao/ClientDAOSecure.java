package ClientAchatSecure.dao;

import ClientAchat.dao.ConnectDB;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ClientDAOSecure {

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

    public boolean verifierClient(String nom, String prenom, int numero) {

        String sql =
                "SELECT id FROM clients WHERE name = ? AND first_name = ? AND id = ?";

        synchronized (ConnectDB.LOCK) {

            try (PreparedStatement ps =
                         ConnectDB.getConnection().prepareStatement(sql)) {

                ps.setString(1, nom);
                ps.setString(2, prenom);
                ps.setInt(3, numero);

                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }

            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        }
    }
}
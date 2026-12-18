package ClientAchat.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class CaddyDAO {

    public String gererGetCaddy(String[] champs) {

        if (champs.length < 2) {
            return "GET_CADDY#ko#Parametres insuffisants";
        }

        try {
            int clientId = Integer.parseInt(champs[1]);

            synchronized (ConnectDB.LOCK) {

                int caddyId = -1;
                double amount = 0;

                String selectCaddy =
                        "SELECT id, amount FROM caddies " +
                                "WHERE client_id = ? AND payed = FALSE " +
                                "ORDER BY id DESC LIMIT 1";

                try (PreparedStatement ps =
                             ConnectDB.getConnection().prepareStatement(selectCaddy)) {

                    ps.setInt(1, clientId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            caddyId = rs.getInt("id");
                            amount = rs.getDouble("amount");
                        }
                    }
                }

                StringBuilder sb = new StringBuilder("GET_CADDY#ok");
                sb.append("#").append(amount);

                if (caddyId == -1) {
                    return sb.toString();
                }

                String sql =
                        "SELECT b.id, b.title, ci.quantity, b.price " +
                                "FROM caddies_items ci " +
                                "JOIN books b ON b.id = ci.book_id " +
                                "WHERE ci.caddy_id = ?";

                try (PreparedStatement ps =
                             ConnectDB.getConnection().prepareStatement(sql)) {

                    ps.setInt(1, caddyId);

                    try (ResultSet rs = ps.executeQuery()) {

                        while (rs.next()) {

                            sb.append("#").append(rs.getInt("id"));
                            sb.append("#").append(rs.getString("title"));
                            sb.append("#").append(rs.getInt("quantity"));
                            sb.append("#").append(rs.getDouble("price"));
                        }
                    }
                }

                return sb.toString();
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "GET_CADDY#ko#" + e.getMessage();
        }
    }

    public String gererCancelCaddy(String[] champs) {

        if (champs.length < 2) {
            return "CANCEL_CADDY#ko#Parametres insuffisants";
        }

        java.sql.Connection connexion = null;

        try {
            int clientId = Integer.parseInt(champs[1]);

            synchronized (ConnectDB.LOCK) {

                connexion = ConnectDB.getConnection();
                connexion.setAutoCommit(false);

                try {
                    int caddyId = -1;

                    String selectCaddy =
                            "SELECT id FROM caddies " +
                                    "WHERE client_id = ? AND payed = FALSE " +
                                    "ORDER BY id DESC LIMIT 1";

                    try (PreparedStatement ps = connexion.prepareStatement(selectCaddy)) {

                        ps.setInt(1, clientId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                caddyId = rs.getInt("id");
                            }
                        }
                    }

                    if (caddyId == -1) {
                        connexion.commit();
                        return "CANCEL_CADDY#ok";
                    }

                    // Récupérer les livres et leurs quantités
                    java.util.ArrayList<int[]> articles = new java.util.ArrayList<>();

                    String selectItems =
                            "SELECT book_id, quantity FROM caddies_items " +
                                    "WHERE caddy_id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(selectItems)) {

                        ps.setInt(1, caddyId);

                        try (ResultSet rs = ps.executeQuery()) {

                            while (rs.next()) {
                                int bookId = rs.getInt("book_id");
                                int quantity = rs.getInt("quantity");

                                articles.add(new int[]{bookId, quantity});
                            }
                        }
                    }

                    // Restituer les quantités au stock
                    String updateStock =
                            "UPDATE books SET stock_quantity = stock_quantity + ? " +
                                    "WHERE id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(updateStock)) {

                        for (int[] article : articles) {

                            ps.setInt(1, article[1]);
                            ps.setInt(2, article[0]);

                            ps.executeUpdate();
                        }
                    }

                    // Supprimer les articles du panier
                    String deleteItems =
                            "DELETE FROM caddies_items WHERE caddy_id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(deleteItems)) {
                        ps.setInt(1, caddyId);
                        ps.executeUpdate();
                    }

                    // Remettre le montant à zéro
                    String updateAmount =
                            "UPDATE caddies SET amount = 0 WHERE id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(updateAmount)) {
                        ps.setInt(1, caddyId);
                        ps.executeUpdate();
                    }

                    connexion.commit();

                    System.out.println("CANCEL_CADDY : stock restauré pour "
                            + articles.size() + " livres.");

                    return "CANCEL_CADDY#ok";

                } catch (Exception e) {
                    connexion.rollback();
                    throw e;

                } finally {
                    connexion.setAutoCommit(true);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "CANCEL_CADDY#ko#" + e.getMessage();
        }
    }

    public String gererClearCaddy(String[] champs) {

        if (champs.length < 2) {
            return "CLEAR_CADDY#ko#Parametres insuffisants";
        }

        try {
            int clientId = Integer.parseInt(champs[1]);

            synchronized (ConnectDB.LOCK) {

                int caddyId = -1;

                String selectCaddy =
                        "SELECT id FROM caddies " +
                                "WHERE client_id = ? AND payed = FALSE " +
                                "ORDER BY id DESC LIMIT 1";

                try (PreparedStatement ps =
                             ConnectDB.getConnection().prepareStatement(selectCaddy)) {

                    ps.setInt(1, clientId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            caddyId = rs.getInt("id");
                        }
                    }
                }

                if (caddyId == -1) {
                    return "CLEAR_CADDY#ko#Panier introuvable";
                }

                int nbItems = 0;

                try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(
                        "SELECT COUNT(*) FROM caddies_items WHERE caddy_id = ?")) {

                    ps.setInt(1, caddyId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            nbItems = rs.getInt(1);
                        }
                    }
                }

                if (nbItems == 0) {
                    return "CLEAR_CADDY#ko#Panier vide";
                }

                String updateStock =
                        "UPDATE books b " +
                                "JOIN caddies_items ci ON b.id = ci.book_id " +
                                "SET b.stock_quantity = b.stock_quantity + ci.quantity " +
                                "WHERE ci.caddy_id = ?";

                try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(updateStock)) {
                    ps.setInt(1, caddyId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(
                        "DELETE FROM caddies_items WHERE caddy_id = ?")) {

                    ps.setInt(1, caddyId);

                    if (ps.executeUpdate() == 0) {
                        return "CLEAR_CADDY#ko#Suppression impossible";
                    }
                }

                try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(
                        "UPDATE caddies SET amount = 0 WHERE id = ?")) {

                    ps.setInt(1, caddyId);
                    ps.executeUpdate();
                }
            }

            return "CLEAR_CADDY#ok";

        } catch (Exception e) {
            e.printStackTrace();
            return "CLEAR_CADDY#ko#" + e.getMessage();
        }
    }

    public String gererPayCaddy(String[] champs) {

        if (champs.length < 2) {
            return "PAY_CADDY#ko#Parametres insuffisants";
        }

        try {
            int clientId = Integer.parseInt(champs[1]);

            synchronized (ConnectDB.LOCK) {

                int caddyId = -1;

                String selectCaddy =
                        "SELECT id FROM caddies " +
                                "WHERE client_id = ? AND payed = FALSE " +
                                "ORDER BY id DESC LIMIT 1";

                try (PreparedStatement ps =
                             ConnectDB.getConnection().prepareStatement(selectCaddy)) {

                    ps.setInt(1, clientId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            caddyId = rs.getInt("id");
                        }
                    }
                }

                if (caddyId == -1) {
                    return "PAY_CADDY#ko#Panier introuvable";
                }

                int nbItems = 0;

                try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(
                        "SELECT COUNT(*) FROM caddies_items WHERE caddy_id = ?")) {

                    ps.setInt(1, caddyId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            nbItems = rs.getInt(1);
                        }
                    }
                }

                if (nbItems == 0) {
                    return "PAY_CADDY#ko#Panier vide";
                }

                try (PreparedStatement ps = ConnectDB.getConnection().prepareStatement(
                        "UPDATE caddies SET payed = TRUE WHERE id = ? AND payed = FALSE")) {

                    ps.setInt(1, caddyId);

                    if (ps.executeUpdate() != 1) {
                        return "PAY_CADDY#ko#Paiement impossible";
                    }
                }
            }

            return "PAY_CADDY#ok";

        } catch (Exception e) {
            e.printStackTrace();
            return "PAY_CADDY#ko#" + e.getMessage();
        }
    }
}
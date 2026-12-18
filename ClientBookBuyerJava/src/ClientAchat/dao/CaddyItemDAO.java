package ClientAchat.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CaddyItemDAO {

    public String gererAddCaddyItem(String[] champs) throws SQLException {

        if (champs.length < 4) {
            return "ADD_CADDY_ITEM#ko#Parametres insuffisants";
        }

        java.sql.Connection connexion = ConnectDB.getConnection();

        try {
            int clientId = Integer.parseInt(champs[1]);
            int bookId = Integer.parseInt(champs[2]);
            int quantity = Integer.parseInt(champs[3]);

            if (quantity <= 0) {
                return "ADD_CADDY_ITEM#ko#Quantite invalide";
            }

            synchronized (ConnectDB.LOCK) {

                connexion.setAutoCommit(false);

                try {
                    // Vérifier et verrouiller le stock du livre.
                    String sqlStock =
                            "SELECT stock_quantity FROM books WHERE id = ? FOR UPDATE";

                    int stock;

                    try (PreparedStatement ps = connexion.prepareStatement(sqlStock)) {
                        ps.setInt(1, bookId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                connexion.rollback();
                                return "ADD_CADDY_ITEM#ko#Livre introuvable";
                            }

                            stock = rs.getInt("stock_quantity");
                        }
                    }

                    if (stock < quantity) {
                        connexion.rollback();
                        return "ADD_CADDY_ITEM#ko#Stock insuffisant";
                    }

                    // Trouver le panier ouvert du client.
                    int caddyId = -1;

                    String sqlCaddy =
                            "SELECT id FROM caddies " +
                                    "WHERE client_id = ? AND payed = FALSE " +
                                    "ORDER BY id DESC LIMIT 1";

                    try (PreparedStatement ps = connexion.prepareStatement(sqlCaddy)) {
                        ps.setInt(1, clientId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                caddyId = rs.getInt("id");
                            }
                        }
                    }

                    // Créer un panier s'il n'existe pas.
                    if (caddyId == -1) {

                        String insertCaddy =
                                "INSERT INTO caddies (client_id, date, amount, payed) " +
                                        "VALUES (?, NOW(), 0, FALSE)";

                        try (PreparedStatement ps = connexion.prepareStatement(
                                insertCaddy, PreparedStatement.RETURN_GENERATED_KEYS)) {

                            ps.setInt(1, clientId);
                            ps.executeUpdate();

                            try (ResultSet rs = ps.getGeneratedKeys()) {
                                if (rs.next()) {
                                    caddyId = rs.getInt(1);
                                }
                            }
                        }
                    }

                    if (caddyId == -1) {
                        connexion.rollback();
                        return "ADD_CADDY_ITEM#ko#Impossible de creer le panier";
                    }

                    // Diminuer le stock immédiatement.
                    String updateStock =
                            "UPDATE books SET stock_quantity = stock_quantity - ? " +
                                    "WHERE id = ? AND stock_quantity >= ?";

                    try (PreparedStatement ps = connexion.prepareStatement(updateStock)) {
                        ps.setInt(1, quantity);
                        ps.setInt(2, bookId);
                        ps.setInt(3, quantity);

                        if (ps.executeUpdate() != 1) {
                            connexion.rollback();
                            return "ADD_CADDY_ITEM#ko#Stock insuffisant";
                        }
                    }

                    // Vérifier si le livre est déjà dans le panier.
                    String selectItem =
                            "SELECT id FROM caddies_items " +
                                    "WHERE caddy_id = ? AND book_id = ?";

                    int itemId = -1;

                    try (PreparedStatement ps = connexion.prepareStatement(selectItem)) {
                        ps.setInt(1, caddyId);
                        ps.setInt(2, bookId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                itemId = rs.getInt("id");
                            }
                        }
                    }

                    // Augmenter la quantité ou créer une ligne.
                    if (itemId != -1) {

                        String updateItem =
                                "UPDATE caddies_items SET quantity = quantity + ? " +
                                        "WHERE id = ?";

                        try (PreparedStatement ps = connexion.prepareStatement(updateItem)) {
                            ps.setInt(1, quantity);
                            ps.setInt(2, itemId);
                            ps.executeUpdate();
                        }

                    } else {

                        String insertItem =
                                "INSERT INTO caddies_items (caddy_id, book_id, quantity) " +
                                        "VALUES (?, ?, ?)";

                        try (PreparedStatement ps = connexion.prepareStatement(insertItem)) {
                            ps.setInt(1, caddyId);
                            ps.setInt(2, bookId);
                            ps.setInt(3, quantity);
                            ps.executeUpdate();
                        }
                    }

                    // Recalculer le montant.
                    String updateAmount =
                            "UPDATE caddies SET amount = (" +
                                    "SELECT COALESCE(SUM(ci.quantity * b.price), 0) " +
                                    "FROM caddies_items ci " +
                                    "JOIN books b ON b.id = ci.book_id " +
                                    "WHERE ci.caddy_id = ?) WHERE id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(updateAmount)) {
                        ps.setInt(1, caddyId);
                        ps.setInt(2, caddyId);
                        ps.executeUpdate();
                    }

                    connexion.commit();
                    return "ADD_CADDY_ITEM#ok";

                } catch (Exception e) {
                    connexion.rollback();
                    throw e;

                } finally {
                    connexion.setAutoCommit(true);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "ADD_CADDY_ITEM#ko#" + e.getMessage();
        }
    }

    public String gererDelCaddyItem(String[] champs) {

        if (champs.length < 4) {
            return "DEL_CADDY_ITEM#ko#Parametres insuffisants";
        }

        java.sql.Connection connexion = null;

        try {
            int clientId = Integer.parseInt(champs[1]);
            int bookId = Integer.parseInt(champs[2]);
            int quantity = Integer.parseInt(champs[3]);

            if (quantity <= 0) {
                return "DEL_CADDY_ITEM#ko#Quantite invalide";
            }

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
                        connexion.rollback();
                        return "DEL_CADDY_ITEM#ko#Panier introuvable";
                    }

                    int presente = 0;

                    String selectItem =
                            "SELECT quantity FROM caddies_items " +
                                    "WHERE caddy_id = ? AND book_id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(selectItem)) {
                        ps.setInt(1, caddyId);
                        ps.setInt(2, bookId);

                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                presente = rs.getInt("quantity");
                            }
                        }
                    }

                    if (presente <= 0) {
                        connexion.rollback();
                        return "DEL_CADDY_ITEM#ko#Livre absent du panier";
                    }

                    int retiree = Math.min(quantity, presente);

                    if (retiree == presente) {

                        String deleteSql =
                                "DELETE FROM caddies_items " +
                                        "WHERE caddy_id = ? AND book_id = ?";

                        try (PreparedStatement ps = connexion.prepareStatement(deleteSql)) {
                            ps.setInt(1, caddyId);
                            ps.setInt(2, bookId);
                            ps.executeUpdate();
                        }

                    } else {

                        String updateSql =
                                "UPDATE caddies_items SET quantity = ? " +
                                        "WHERE caddy_id = ? AND book_id = ?";

                        try (PreparedStatement ps = connexion.prepareStatement(updateSql)) {
                            ps.setInt(1, presente - retiree);
                            ps.setInt(2, caddyId);
                            ps.setInt(3, bookId);
                            ps.executeUpdate();
                        }
                    }

                    String updateStock =
                            "UPDATE books SET stock_quantity = stock_quantity + ? WHERE id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(updateStock)) {
                        ps.setInt(1, retiree);
                        ps.setInt(2, bookId);
                        ps.executeUpdate();
                    }

                    String updateAmount =
                            "UPDATE caddies SET amount = (" +
                                    "SELECT COALESCE(SUM(ci.quantity * b.price), 0) " +
                                    "FROM caddies_items ci " +
                                    "JOIN books b ON b.id = ci.book_id " +
                                    "WHERE ci.caddy_id = ?) WHERE id = ?";

                    try (PreparedStatement ps = connexion.prepareStatement(updateAmount)) {
                        ps.setInt(1, caddyId);
                        ps.setInt(2, caddyId);
                        ps.executeUpdate();
                    }

                    connexion.commit();
                    return "DEL_CADDY_ITEM#ok";

                } catch (Exception e) {
                    connexion.rollback();
                    throw e;

                } finally {
                    connexion.setAutoCommit(true);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "DEL_CADDY_ITEM#ko#" + e.getMessage();
        }
    }

}
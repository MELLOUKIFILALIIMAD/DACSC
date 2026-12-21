package ClientAchatSecure.dao;

import ClientAchat.dao.ConnectDB;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class BookDAOSecure {

    public String gererSelectBook(String[] champs) {

        if (champs.length < 6) {
            return "SELECT_BOOK#ko#Parametres insuffisants";
        }

        String titre = champs[1];
        String auteur = champs[2];
        String sujet = champs[3];

        double prixMin = 0;
        double prixMax = Double.MAX_VALUE;

        try {
            if (!champs[4].trim().isEmpty()) {
                prixMin = Double.parseDouble(champs[4]);
            }

            if (!champs[5].trim().isEmpty()) {
                if (!champs[5].equals("0")) {
                    prixMax = Double.parseDouble(champs[5]);
                }
            }

            if (prixMin < 0 || prixMax < 0 || prixMin > prixMax) {
                return "SELECT_BOOK#ko#Prix invalides";
            }

        } catch (NumberFormatException e) {
            return "SELECT_BOOK#ko#Prix invalides";
        }

        StringBuilder sb = new StringBuilder("SELECT_BOOK#ok");

        String sql =
                "SELECT b.id, b.title, a.last_name, b.publish_year, " +
                        "b.price, b.stock_quantity " +
                        "FROM books b " +
                        "JOIN authors a ON b.author_id = a.id " +
                        "JOIN subjects s ON b.subject_id = s.id " +
                        "WHERE b.title LIKE ? " +
                        "AND a.last_name LIKE ? " +
                        "AND s.name LIKE ? " +
                        "AND b.price >= ? " +
                        "AND b.price <= ?";

        synchronized (ConnectDB.LOCK) {

            try (PreparedStatement ps =
                         ConnectDB.getConnection().prepareStatement(sql)) {

                ps.setString(1, "%" + titre + "%");
                ps.setString(2, "%" + auteur + "%");
                ps.setString(3, "%" + sujet + "%");
                ps.setDouble(4, prixMin);
                ps.setDouble(5, prixMax);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        sb.append("#").append(rs.getInt("id"))
                                .append("#").append(rs.getString("title"))
                                .append("#").append(rs.getString("last_name"))
                                .append("#").append(rs.getInt("publish_year"))
                                .append("#").append(rs.getDouble("price"))
                                .append("#").append(rs.getInt("stock_quantity"));
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
                return "SELECT_BOOK#ko#Erreur SQL : " + e.getMessage();
            }
        }

        return sb.toString();
    }
}
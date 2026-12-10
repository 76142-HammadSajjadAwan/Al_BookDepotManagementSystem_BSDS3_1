/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.bookdepotandstationerymanagementsystem;
import com.mycompany.bookdepotbackend.DatabaseManager;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
/**
 *
 * @author Hammad Sajjad Awan
 */
public class BookDepotAndStationeryManagementSystem {

    public static void main(String[] args) {
    
        try {
            DatabaseManager.initializeDatabase();

            SwingUtilities.invokeLater(() -> {
                new LoginFrame().setVisible(true);
            });

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                    null,
                    "Database could not start:\n" + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}

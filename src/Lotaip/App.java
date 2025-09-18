package Lotaip;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
// Importa el Login que está en el package Forms
import Forms.LoginForm;

public class App {
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignore) {}

        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}

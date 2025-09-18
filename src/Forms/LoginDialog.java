package Forms;

import ConexionBD.User;
import ConexionBD.UserDAO;

import javax.swing.*;
import java.awt.*;

public class LoginDialog extends JDialog {

    private final JComboBox<String> cbUsuario = new JComboBox<>();
    private final JPasswordField txtContrasena = new JPasswordField();
    private final JTextField txtDepartamento = new JTextField();
    private final JTextField txtPerfil = new JTextField();

    private final UserDAO dao = new UserDAO();
    private User selectedUser = null;
    private User loggedUser = null;

    public LoginDialog(Frame owner) {
        super(owner, "Login", true); // modal
        buildUI();
        loadUsers();
        pack();
        setResizable(false);
        setLocationRelativeTo(null); // centrado en pantalla
    }

    public User getLoggedUser() {
        return loggedUser;
    }

    private void buildUI() {
        txtDepartamento.setEditable(false);
        txtPerfil.setEditable(false);

        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;

        int row = 0;
        gc.gridx = 0;
        gc.gridy = row;
        p.add(new JLabel("Usuario:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        p.add(cbUsuario, gc);

        gc.gridx = 0;
        gc.gridy = row;
        p.add(new JLabel("Contraseña:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        p.add(txtContrasena, gc);

        gc.gridx = 0;
        gc.gridy = row;
        p.add(new JLabel("Departamento:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        p.add(txtDepartamento, gc);

        gc.gridx = 0;
        gc.gridy = row;
        p.add(new JLabel("Perfil:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        p.add(txtPerfil, gc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnCancelar = new JButton("Cancelar");
        JButton btnIngresar = new JButton("Ingresar");
        buttons.add(btnCancelar);
        buttons.add(btnIngresar);

        setLayout(new BorderLayout(8, 8));
        add(p, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        // Eventos
        cbUsuario.addItemListener(e -> {
            if (e.getStateChange() == java.awt.event.ItemEvent.SELECTED) {
                loadSelectedUserMeta(); // tu método actual
            }
        });
        btnIngresar.addActionListener(e -> doLogin());

        getRootPane().setDefaultButton(btnIngresar);
    }

    private void loadUsers() {
        cbUsuario.setEnabled(false);
        cbUsuario.removeAllItems();
        new SwingWorker<java.util.List<String>, Void>() {
            @Override
            protected java.util.List<String> doInBackground() throws Exception {
                return dao.listUsernamesActive();
            }

            @Override
            protected void done() {
                try {
                    for (String u : get()) {
                        cbUsuario.addItem(u);
                    }
                    if (cbUsuario.getItemCount() > 0) {
                        cbUsuario.setSelectedIndex(0);
                        loadSelectedUserMeta(); // puedes dejar esto síncrono: hará 1 query
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LoginDialog.this, "Error cargando usuarios: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                } finally {
                    cbUsuario.setEnabled(true);
                }
            }
        }.execute();
    }

    private void loadSelectedUserMeta() {
        String username = (String) cbUsuario.getSelectedItem();
        if (username == null) {
            return;
        }
        txtDepartamento.setText("");
        txtPerfil.setText("");
        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() throws Exception {
                return dao.getByUsername(username);
            }

            @Override
            protected void done() {
                try {
                    User u = get();
                    if (u != null) {
                        txtDepartamento.setText(u.getDepartamento());
                        txtPerfil.setText(u.getPerfil());
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(LoginDialog.this, "Error leyendo usuario: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void doLogin() {
        String username = (String) cbUsuario.getSelectedItem();

        if (username == null || username.isBlank() || username.startsWith("--")) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario.", "Atención", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Fallback: si aún no está cargado selectedUser, lo leemos ahora
        if (selectedUser == null || !username.equalsIgnoreCase(selectedUser.getUsuario())) {
            try {
                selectedUser = dao.getByUsername(username);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error leyendo usuario: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (selectedUser == null) {
                JOptionPane.showMessageDialog(this, "Usuario no encontrado.", "Atención", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        String pass = new String(txtContrasena.getPassword());
        if (pass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese la contraseña.", "Atención", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (pass.equals(selectedUser.getContrasena()) && selectedUser.isEstado()) {
            loggedUser = selectedUser;
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Credenciales inválidas o usuario inactivo.",
                    "Login fallido", JOptionPane.ERROR_MESSAGE);
        }
    }
}

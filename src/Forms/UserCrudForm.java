package Forms;

import ConexionBD.User;
import ConexionBD.UserDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;

public class UserCrudForm extends JInternalFrame {

    // Campos
    private final JTextField txtId = new JTextField();
    private final JTextField txtUsuario = new JTextField();
    private final JPasswordField txtContrasena = new JPasswordField();
    private final JCheckBox chkVerPass = new JCheckBox("ver");
    private char echoDefault;
    private final JComboBox<String> cbDepartamento = new JComboBox<>();
    private final JComboBox<String> cbPerfil = new JComboBox<>(new String[]{"ADMIN", "USER"});
    private final JCheckBox chkEstado = new JCheckBox("Activo", true);

    // Tabla
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Id", "Usuario", "Departamento", "Perfil", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    // DAO
    private final UserDAO userDao = new UserDAO();

    public UserCrudForm() {
        super("Usuarios (CRUD)", true, true, true, true);
        setSize(900, 550);
        setLocation(40, 40);
        buildUI();
        echoDefault = txtContrasena.getEchoChar();   // <- guarda el echoChar actual
        loadTable();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --------- FORM + BOTONES (arriba) ----------
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        int row = 0;

        txtId.setEnabled(false);

        // Id
        gc.gridx = 0;
        gc.gridy = row;
        form.add(new JLabel("Id:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        form.add(txtId, gc);

        // Usuario
        gc.gridx = 0;
        gc.gridy = row;
        form.add(new JLabel("Usuario:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        form.add(txtUsuario, gc);

        // Contraseña + ver
        JPanel passPanel = new JPanel(new BorderLayout(4, 0));
        passPanel.add(txtContrasena, BorderLayout.CENTER);
        passPanel.add(chkVerPass, BorderLayout.EAST);
        gc.gridx = 0;
        gc.gridy = row;
        form.add(new JLabel("Contraseña:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        form.add(passPanel, gc);

        // Departamento
        gc.gridx = 0;
        gc.gridy = row;
        form.add(new JLabel("Departamento:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        form.add(cbDepartamento, gc);

        // Perfil
        gc.gridx = 0;
        gc.gridy = row;
        form.add(new JLabel("Perfil:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        form.add(cbPerfil, gc);

        // Estado
        gc.gridx = 0;
        gc.gridy = row;
        form.add(new JLabel("Estado:"), gc);
        gc.gridx = 1;
        gc.gridy = row++;
        form.add(chkEstado, gc);

        // Botones
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnNuevo = new JButton("Nuevo");
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnRefrescar = new JButton("Refrescar");
        buttons.add(btnNuevo);
        buttons.add(btnGuardar);
        buttons.add(btnActualizar);
        buttons.add(btnEliminar);
        buttons.add(btnRefrescar);

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(form, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.CENTER);

        // --------- TABLA (centro, se redimensiona) ----------
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sp = new JScrollPane(table);

        root.add(top, BorderLayout.NORTH);
        root.add(sp, BorderLayout.CENTER); // clave para que crezca con la ventana
        setContentPane(root);

        // Eventos
        btnNuevo.addActionListener(e -> clearForm());
        btnGuardar.addActionListener(e -> saveUser());
        btnActualizar.addActionListener(e -> updateUser());
        btnEliminar.addActionListener(e -> deleteUser());
        btnRefrescar.addActionListener(e -> {
            loadTable();
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                fillFormFromSelection();
            }
        });

        chkVerPass.addActionListener(e -> toggleShowPassword());
    }

    private void toggleShowPassword() {
        if (chkVerPass.isSelected()) {
            txtContrasena.setEchoChar((char) 0);      // muestra texto
        } else {
            txtContrasena.setEchoChar(echoDefault);   // restaura el carácter por defecto
        }
    }

    private void loadTable() {
        model.setRowCount(0);
        new SwingWorker<java.util.List<User>, Void>() {
            @Override
            protected java.util.List<User> doInBackground() throws Exception {
                return userDao.listAll();
            }

            @Override
            protected void done() {
                try {
                    for (User u : get()) {
                        model.addRow(new Object[]{u.getId(), u.getUsuario(), u.getDepartamento(),
                            u.getPerfil(), u.isEstado() ? "Activo" : "Inactivo"});
                    }
                } catch (Exception ex) {
                    showError("Error cargando usuarios: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void fillFormFromSelection() {
        int i = table.getSelectedRow();
        if (i < 0) {
            return;
        }
        Integer id = (Integer) model.getValueAt(i, 0);
        String usuario = (String) model.getValueAt(i, 1);
        String depto = (String) model.getValueAt(i, 2);
        String perfil = (String) model.getValueAt(i, 3);
        String estado = (String) model.getValueAt(i, 4);

        txtId.setText(String.valueOf(id));
        txtUsuario.setText(usuario);
        cbPerfil.setSelectedItem(perfil);
        chkEstado.setSelected("Activo".equalsIgnoreCase(estado));

        // Selecciona el departamento (si no está en el combo, lo agrega temporalmente)
        ComboBoxModel<String> m = cbDepartamento.getModel();
        boolean found = false;
        for (int k = 0; k < m.getSize(); k++) {
            if (depto != null && depto.equals(m.getElementAt(k))) {
                cbDepartamento.setSelectedIndex(k);
                found = true;
                break;
            }
        }
        if (!found && depto != null && !depto.isBlank()) {
            cbDepartamento.addItem(depto);
            cbDepartamento.setSelectedItem(depto);
        }

        // Por seguridad no mostramos la contraseña
        txtContrasena.setText("");
        chkVerPass.setSelected(false);
        toggleShowPassword();
        txtContrasena.setEchoChar(echoDefault);
    }

    private void clearForm() {
        txtId.setText("");
        txtUsuario.setText("");
        txtContrasena.setText("");
        chkVerPass.setSelected(false);
        txtContrasena.setEchoChar(echoDefault);
        toggleShowPassword();
        if (cbDepartamento.getItemCount() > 0) {
            cbDepartamento.setSelectedIndex(0);
        }
        cbPerfil.setSelectedIndex(0);
        chkEstado.setSelected(true);
        table.clearSelection();
    }

    private void saveUser() {
        String usuario = txtUsuario.getText().trim();
        String pass = new String(txtContrasena.getPassword());
        String depto = (String) cbDepartamento.getSelectedItem();
        String perfil = (String) cbPerfil.getSelectedItem();
        boolean estado = chkEstado.isSelected();

        if (usuario.isEmpty() || pass.isEmpty()) {
            showWarn("Usuario y contraseña son obligatorios.");
            return;
        }
        if (depto == null || depto.startsWith("--")) {
            showWarn("Seleccione un departamento válido.");
            return;
        }

        User u = new User(null, usuario, pass, depto, perfil, estado);
        try {
            int id = userDao.insert(u);
            showInfo("Usuario creado (Id " + id + ").");
            clearForm();
            loadTable();
        } catch (SQLException ex) {
            showError("No se pudo crear: " + ex.getMessage());
        }
    }

    private void updateUser() {
        if (txtId.getText().isEmpty()) {
            showWarn("Seleccione un usuario de la tabla.");
            return;
        }

        Integer id = Integer.valueOf(txtId.getText());
        String usuario = txtUsuario.getText().trim();
        String pass = new String(txtContrasena.getPassword());
        String depto = (String) cbDepartamento.getSelectedItem();
        String perfil = (String) cbPerfil.getSelectedItem();
        boolean estado = chkEstado.isSelected();

        if (depto == null || depto.startsWith("--")) {
            showWarn("Seleccione un departamento válido.");
            return;
        }

        // Si la contraseña está vacía, mantenemos la actual (consulta por username)
        if (pass.isEmpty()) {
            try {
                User actual = userDao.getByUsername(usuario);
                if (actual != null) {
                    pass = actual.getContrasena();
                }
            } catch (SQLException ignored) {
            }
        }

        User u = new User(id, usuario, pass, depto, perfil, estado);
        try {
            if (userDao.update(u)) {
                showInfo("Usuario actualizado.");
                clearForm();
                loadTable();
            }
        } catch (SQLException ex) {
            showError("No se pudo actualizar: " + ex.getMessage());
        }
    }

    private void deleteUser() {
        if (txtId.getText().isEmpty()) {
            showWarn("Seleccione un usuario de la tabla.");
            return;
        }
        int r = JOptionPane.showConfirmDialog(this, "¿Eliminar el usuario seleccionado?", "Confirmación",
                JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            int id = Integer.parseInt(txtId.getText());
            if (userDao.delete(id)) {
                showInfo("Usuario eliminado.");
                clearForm();
                loadTable();
            }
        } catch (SQLException ex) {
            showError("No se pudo eliminar: " + ex.getMessage());
        }
    }

    private void showInfo(String m) {
        JOptionPane.showMessageDialog(this, m, "Info", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showWarn(String m) {
        JOptionPane.showMessageDialog(this, m, "Atención", JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String m) {
        JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE);
    }
}

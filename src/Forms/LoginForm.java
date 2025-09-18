package Forms;

import ConexionBD.DB;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class LoginForm extends JFrame {
    // Controles
    private JComboBox<UserItem> cboUsuario;
    private JComboBox<String> cboPerfil;          // valores distintos de usuarios.perfil
    private JComboBox<String> cboDepartamento;    // valores distintos de usuarios.departamento
    private JPasswordField txtPassword;
    private JButton btnIngresar, btnCancelar;

    // Cache de usuarios por id (para sincronizar combo Perfil/Departamento)
    private final Map<Integer, UsuarioRow> usuariosMap = new HashMap<>();

    public LoginForm() {
        initComponents();
        cargarUsuarios();
        cargarPerfiles();
        cargarDepartamentos();
        sincronizarPorUsuario(); // al primer usuario seleccionado
    }

    private void initComponents() {
        setTitle("Acceso — PROYECTO LOTAIP");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel lblUsuario = new JLabel("Usuario:");
        JLabel lblPerfil  = new JLabel("Perfil:");
        JLabel lblDepto   = new JLabel("Departamento:");
        JLabel lblClave   = new JLabel("Contraseña:");

        cboUsuario      = new JComboBox<>();
        cboPerfil       = new JComboBox<>();
        cboDepartamento = new JComboBox<>();
        txtPassword     = new JPasswordField(18);

        btnIngresar = new JButton("Ingresar");
        btnCancelar = new JButton("Cancelar");

        btnIngresar.addActionListener(e -> intentarLogin());
        btnCancelar.addActionListener(e -> System.exit(0));

        // ENTER en password => intentarLogin
        txtPassword.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) intentarLogin();
            }
        });

        // Cambiar usuario => sincroniza perfil/departamento
        cboUsuario.addActionListener(e -> sincronizarPorUsuario());

        // Layout
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 8, 6, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;

        int r = 0;
        g.gridx = 0; g.gridy = r; g.weightx = 0; form.add(lblUsuario, g);
        g.gridx = 1; g.weightx = 1; form.add(cboUsuario, g); r++;

        g.gridx = 0; g.gridy = r; g.weightx = 0; form.add(lblPerfil, g);
        g.gridx = 1; g.weightx = 1; form.add(cboPerfil, g); r++;

        g.gridx = 0; g.gridy = r; g.weightx = 0; form.add(lblDepto, g);
        g.gridx = 1; g.weightx = 1; form.add(cboDepartamento, g); r++;

        g.gridx = 0; g.gridy = r; g.weightx = 0; form.add(lblClave, g);
        g.gridx = 1; g.weightx = 1; form.add(txtPassword, g); r++;

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(btnCancelar);
        botones.add(btnIngresar);

        g.gridx = 0; g.gridy = r; g.gridwidth = 2; g.weightx = 1; form.add(botones, g);

        add(form, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);
    }

    // ===== Cargas =====

    private void cargarUsuarios() {
        usuariosMap.clear();
        DefaultComboBoxModel<UserItem> m = new DefaultComboBoxModel<>();

        String sql = "SELECT id, usuario, perfil, departamento FROM public.usuarios " +
                     "WHERE estado = TRUE ORDER BY usuario";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String usuario = rs.getString("usuario");
                String perfil = rs.getString("perfil");
                String depto  = rs.getString("departamento");
                usuariosMap.put(id, new UsuarioRow(id, usuario, perfil, depto));
                m.addElement(new UserItem(id, usuario));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cargando usuarios: " + ex.getMessage());
        }
        cboUsuario.setModel(m);
        if (m.getSize() > 0) cboUsuario.setSelectedIndex(0);
    }

    private void cargarPerfiles() {
        DefaultComboBoxModel<String> m = new DefaultComboBoxModel<>();
        String sql = "SELECT DISTINCT perfil FROM public.usuarios " +
                     "WHERE perfil IS NOT NULL AND perfil<>'' ORDER BY perfil";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.addElement(rs.getString(1));
        } catch (Exception ex) {
            // valores por defecto si falla
            m.addElement("ADMINISTRADOR");
            m.addElement("EMPLEADO");
        }
        cboPerfil.setModel(m);
    }

    private void cargarDepartamentos() {
        DefaultComboBoxModel<String> m = new DefaultComboBoxModel<>();
        String sql = "SELECT DISTINCT departamento FROM public.usuarios " +
                     "WHERE departamento IS NOT NULL AND departamento<>'' ORDER BY departamento";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) m.addElement(rs.getString(1));
        } catch (Exception ex) {
            m.addElement("(Sin departamento)");
        }
        cboDepartamento.setModel(m);
    }

    private void sincronizarPorUsuario() {
        UserItem uItem = (UserItem) cboUsuario.getSelectedItem();
        if (uItem == null) return;
        UsuarioRow u = usuariosMap.get(uItem.id);
        if (u == null) return;

        if (u.perfil != null) cboPerfil.setSelectedItem(u.perfil);
        if (u.departamento != null) cboDepartamento.setSelectedItem(u.departamento);
    }

    // ===== Login =====

    private void intentarLogin() {
        UserItem uItem = (UserItem) cboUsuario.getSelectedItem();
        if (uItem == null) {
            JOptionPane.showMessageDialog(this, "Seleccione un usuario.");
            return;
        }
        String pass = new String(txtPassword.getPassword());
        if (pass.isBlank()) {
            JOptionPane.showMessageDialog(this, "Ingrese la contraseña.");
            return;
        }

        String sql = "SELECT id, perfil FROM public.usuarios " +
                     "WHERE id = ? AND contrasena = ? AND estado = TRUE";
        // Si usas hash, cambia por: contrasena = crypt(?, contrasena)

        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, uItem.id);
            ps.setString(2, pass);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    JOptionPane.showMessageDialog(this, "Credenciales inválidas o usuario inactivo.");
                    return;
                }
                String perfil = rs.getString("perfil"); // ADMINISTRADOR | EMPLEADO (o lo que manejes)
                abrirMainConRol(perfil);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al iniciar sesión: " + ex.getMessage());
        }
    }

    private void abrirMainConRol(String rolNombre) {
        MainFrame mf = new MainFrame(rolNombre);
        mf.setExtendedState(JFrame.MAXIMIZED_BOTH);
        mf.setLocationRelativeTo(null);
        mf.setVisible(true);
        dispose();
    }

    // ===== Tipos auxiliares =====
    private static class UserItem {
        final int id; final String usuario;
        UserItem(int id, String usuario) { this.id = id; this.usuario = usuario; }
        @Override public String toString() { return usuario; }
    }
    private static class UsuarioRow {
        final int id; final String usuario; final String perfil; final String departamento;
        UsuarioRow(int id, String usuario, String perfil, String departamento) {
            this.id = id; this.usuario = usuario; this.perfil = perfil; this.departamento = departamento;
        }
    }
}

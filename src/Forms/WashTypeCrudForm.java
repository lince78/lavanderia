package Forms;

import ConexionBD.WashType;
import ConexionBD.WashTypeDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class WashTypeCrudForm extends JInternalFrame {

    private final JTextField txtId = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JCheckBox chkEstado = new JCheckBox("Activo", true);

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Id","Nombre","Estado"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final WashTypeDAO dao = new WashTypeDAO();

    public WashTypeCrudForm() {
        super("Tipos de lavado (CRUD)", true, true, true, true);
        setSize(700, 450);
        setLocation(60, 60);
        buildUI();
        loadTable();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(8,8));
        root.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // --- Formulario superior ---
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4,4,4,4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        int row=0;

        txtId.setEnabled(false);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Id:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(txtId, gc);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Nombre:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(txtNombre, gc);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Estado:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(chkEstado, gc);

        // --- Botones ---
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnNuevo = new JButton("Nuevo");
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnRefrescar = new JButton("Refrescar");
        buttons.add(btnNuevo); buttons.add(btnGuardar); buttons.add(btnActualizar);
        buttons.add(btnEliminar); buttons.add(btnRefrescar);

        // --- Tabla central (redimensionable) ---
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sp = new JScrollPane(table);

        JPanel top = new JPanel(new BorderLayout(8,8));
        top.add(form, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.CENTER);

        root.add(top, BorderLayout.NORTH);
        root.add(sp, BorderLayout.CENTER);

        setContentPane(root);

        // Eventos
        btnNuevo.addActionListener(e -> clearForm());
        btnGuardar.addActionListener(e -> save());
        btnActualizar.addActionListener(e -> update());
        btnEliminar.addActionListener(e -> deleteSel());
        btnRefrescar.addActionListener(e -> loadTable());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) fillFromSelection(); });
    }

    private void loadTable() {
        model.setRowCount(0);
        try {
            List<WashType> list = dao.listAll();
            for (WashType d : list) {
                model.addRow(new Object[]{ d.getId(), d.getNombre(), d.isEstado() ? "Activo" : "Inactivo" });
            }
        } catch (SQLException ex) {
            error("Error cargando tipos de lavado: " + ex.getMessage());
        }
    }

    private void fillFromSelection() {
        int i = table.getSelectedRow();
        if (i < 0) return;
        txtId.setText(String.valueOf(model.getValueAt(i, 0)));
        txtNombre.setText((String) model.getValueAt(i, 1));
        chkEstado.setSelected("Activo".equalsIgnoreCase((String) model.getValueAt(i, 2)));
    }

    private void clearForm() {
        txtId.setText("");
        txtNombre.setText("");
        chkEstado.setSelected(true);
        table.clearSelection();
    }

    private void save() {
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) { warn("Ingrese el nombre del tipo de lavado."); return; }
        try {
            if (dao.existsByName(nombre)) { warn("Ya existe un tipo de lavado con ese nombre."); return; }
            WashType d = new WashType(null, nombre, chkEstado.isSelected());
            int id = dao.insert(d);
            info("Tipo de lavado creado (Id " + id + ").");
            clearForm();
            loadTable();
        } catch (SQLException ex) {
            error("No se pudo crear: " + ex.getMessage());
        }
    }

    private void update() {
        if (txtId.getText().isEmpty()) { warn("Seleccione un registro."); return; }
        String nombre = txtNombre.getText().trim();
        if (nombre.isEmpty()) { warn("Ingrese el nombre del tipo de lavado."); return; }
        try {
            WashType d = new WashType(Integer.valueOf(txtId.getText()), nombre, chkEstado.isSelected());
            if (dao.update(d)) {
                info("Tipo de lavado actualizado.");
                clearForm();
                loadTable();
            }
        } catch (SQLException ex) {
            error("No se pudo actualizar: " + ex.getMessage());
        }
    }

    private void deleteSel() {
        if (txtId.getText().isEmpty()) { warn("Seleccione un registro."); return; }
        int r = JOptionPane.showConfirmDialog(this, "¿Eliminar el tipo de lavado seleccionado?", "Confirmación",
                JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            if (dao.delete(Integer.parseInt(txtId.getText()))) {
                info("Tipo de lavado eliminado.");
                clearForm();
                loadTable();
            }
        } catch (SQLException ex) {
            error("No se pudo eliminar: " + ex.getMessage());
        }
    }

    private void info(String m){ JOptionPane.showMessageDialog(this, m, "Info", JOptionPane.INFORMATION_MESSAGE); }
    private void warn(String m){ JOptionPane.showMessageDialog(this, m, "Atención", JOptionPane.WARNING_MESSAGE); }
    private void error(String m){ JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE); }
}

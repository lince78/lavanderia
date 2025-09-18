package Forms;

import ConexionBD.DailyMovement;
import ConexionBD.DailyMovementDAO;
import ConexionBD.IncomeWashDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

public class DailyMovementsForm extends JInternalFrame {

    private final JSpinner spFecha = new JSpinner(new SpinnerDateModel());
    private final JTextField txtId = new JTextField();
    private final JTextField txtDesc = new JTextField();
    private final JTextField txtProv = new JTextField();

    // INGRESOS
    private final JTextField txtIngCosto = new JTextField();
    private final JTextField txtIngPct   = new JTextField("12"); // % por defecto
    private final JTextField txtIngIva   = new JTextField();
    private final JTextField txtIngTotal = new JTextField();

    // EGRESOS
    private final JTextField txtEgrCosto = new JTextField();
    private final JTextField txtEgrIva   = new JTextField();
    private final JTextField txtEgrTotal = new JTextField();

    // Totales en la parte inferior
    private final JLabel lbSumIngCosto = new JLabel("$0.00");
    private final JLabel lbSumIngIva   = new JLabel("$0.00");
    private final JLabel lbSumIngTotal = new JLabel("$0.00");
    private final JLabel lbSumEgrCosto = new JLabel("$0.00");
    private final JLabel lbSumEgrIva   = new JLabel("$0.00");
    private final JLabel lbSumEgrTotal = new JLabel("$0.00");
    private final JLabel lbIngresosLavadoDia = new JLabel("$0.00"); // suma del Form 1

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Id","Descripción","Proveedor",
                    "Ing Costo","%","Ing IVA","Ing Total",
                    "Egr Costo","Egr IVA","Egr Total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    private final DailyMovementDAO dao = new DailyMovementDAO();
    private final IncomeWashDAO ingresoLavadoDao = new IncomeWashDAO();

    public DailyMovementsForm() {
        super("Ingresos / Egresos diarios", true, true, true, true);
        setSize(1000, 620);
        setLocation(80, 80);
        buildUI();
        setEditors();
        loadTable();
        refreshIngresosLavadoDelDia();
        recalcTotalsFooter();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(8,8));
        root.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        // --------- Formulario superior ----------
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3,3,3,3);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;

        int row=0;
        txtId.setEnabled(false);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Id:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(txtId, gc);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Fecha:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(spFecha, gc);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Descripción:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(txtDesc, gc);

        gc.gridx=0; gc.gridy=row; form.add(new JLabel("Proveedor:"), gc);
        gc.gridx=1; gc.gridy=row++; form.add(txtProv, gc);

        // Bloque Ingresos
        JPanel ing = new JPanel(new GridLayout(2,4,6,4));
        ing.setBorder(BorderFactory.createTitledBorder("Ingresos"));
        ing.add(new JLabel("Costo"));
        ing.add(new JLabel("%"));
        ing.add(new JLabel("IVA"));
        ing.add(new JLabel("Total"));
        ing.add(txtIngCosto);
        ing.add(txtIngPct);
        ing.add(txtIngIva);
        ing.add(txtIngTotal);

        // Bloque Egresos
        JPanel egr = new JPanel(new GridLayout(2,3,6,4));
        egr.setBorder(BorderFactory.createTitledBorder("Egresos"));
        egr.add(new JLabel("Costo"));
        egr.add(new JLabel("IVA"));
        egr.add(new JLabel("Total"));
        egr.add(txtEgrCosto);
        egr.add(txtEgrIva);
        egr.add(txtEgrTotal);

        JPanel blocks = new JPanel(new GridLayout(1,2,8,8));
        blocks.add(ing);
        blocks.add(egr);

        // Botones
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnNuevo = new JButton("Nuevo");
        JButton btnGuardar = new JButton("Guardar");
        JButton btnActualizar = new JButton("Actualizar");
        JButton btnEliminar = new JButton("Eliminar");
        JButton btnRefrescar = new JButton("Refrescar");
        JButton btnRecalc = new JButton("Recalcular");
        JButton btnRefreshLavado = new JButton("Ingresos Lavado (refresh)");
        buttons.add(btnNuevo); buttons.add(btnGuardar); buttons.add(btnActualizar);
        buttons.add(btnEliminar); buttons.add(btnRefrescar); buttons.add(btnRecalc);
        buttons.add(btnRefreshLavado);

        JPanel top = new JPanel(new BorderLayout(8,8));
        top.add(form, BorderLayout.NORTH);
        top.add(blocks, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        // Tabla
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sp = new JScrollPane(table);

        // Footer: sumatorias
        JPanel footer = new JPanel(new GridLayout(3,1));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row1.add(new JLabel("Ingresos Lavado (día):")); row1.add(lbIngresosLavadoDia);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row2.add(new JLabel("Sum. ING - Costo: ")); row2.add(lbSumIngCosto);
        row2.add(new JLabel("  IVA: ")); row2.add(lbSumIngIva);
        row2.add(new JLabel("  Total: ")); row2.add(lbSumIngTotal);

        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row3.add(new JLabel("Sum. EGR - Costo: ")); row3.add(lbSumEgrCosto);
        row3.add(new JLabel("  IVA: ")); row3.add(lbSumEgrIva);
        row3.add(new JLabel("  Total: ")); row3.add(lbSumEgrTotal);

        footer.add(row1); footer.add(row2); footer.add(row3);

        root.add(top, BorderLayout.NORTH);
        root.add(sp, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);

        // Eventos
        btnNuevo.addActionListener(e -> clearForm());
        btnGuardar.addActionListener(e -> save());
        btnActualizar.addActionListener(e -> update());
        btnEliminar.addActionListener(e -> deleteSel());
        btnRefrescar.addActionListener(e -> { loadTable(); refreshIngresosLavadoDelDia(); });
        btnRecalc.addActionListener(e -> recalcFromInputs());
        btnRefreshLavado.addActionListener(e -> refreshIngresosLavadoDelDia());

        table.getSelectionModel().addListSelectionListener(e -> { if(!e.getValueIsAdjusting()) fillFromSelection(); });

        // Autocalcular al cambiar costo/% (ingresos) y costo (egresos)
        java.awt.event.KeyAdapter calc = new java.awt.event.KeyAdapter() {
            @Override public void keyReleased(java.awt.event.KeyEvent e) { recalcFromInputs(); }
        };
        txtIngCosto.addKeyListener(calc);
        txtIngPct.addKeyListener(calc);
        txtEgrCosto.addKeyListener(calc);
    }

    private void setEditors() {
        spFecha.setEditor(new JSpinner.DateEditor(spFecha, "yyyy-MM-dd"));
        spFecha.setValue(Date.valueOf(LocalDate.now()));
        // Campos calculados no editables
        txtIngIva.setEditable(false);
        txtIngTotal.setEditable(false);
        txtEgrIva.setEditable(false);
        txtEgrTotal.setEditable(false);
    }

    private Date getFecha() {
        java.util.Date d = (java.util.Date) spFecha.getValue();
        return new Date(d.getTime());
    }

    private BigDecimal bd(String s){
        if (s==null || s.trim().isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(s.trim().replace(",", "."));
    }
    private String fmt(BigDecimal b){ return "$" + b.setScale(2, RoundingMode.HALF_UP); }

    private void recalcFromInputs() {
        BigDecimal ingCosto = bd(txtIngCosto.getText());
        BigDecimal pct = bd(txtIngPct.getText()); // 12 -> 12%
        BigDecimal ingIva = ingCosto.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal ingTot = ingCosto.add(ingIva);

        BigDecimal egrCosto = bd(txtEgrCosto.getText());
        BigDecimal egrIva = egrCosto.multiply(new BigDecimal("12")).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP); // si quieres % fijo 12%
        // Si el IVA de egresos también depende de %, agrega txtEgrPct y cámbialo igual que ingreso.
        BigDecimal egrTot = egrCosto.add(egrIva);

        txtIngIva.setText(ingIva.toPlainString());
        txtIngTotal.setText(ingTot.toPlainString());
        txtEgrIva.setText(egrIva.toPlainString());
        txtEgrTotal.setText(egrTot.toPlainString());
    }

    private void loadTable() {
        model.setRowCount(0);
        try {
            List<DailyMovement> list = dao.listByDate(getFecha());
            for (DailyMovement m : list) {
                model.addRow(new Object[]{
                    m.getId(), m.getDescripcion(), m.getProveedor(),
                    m.getIngCosto(), m.getIngPorcentaje(), m.getIngIva(), m.getIngTotal(),
                    m.getEgrCosto(), m.getEgrIva(), m.getEgrTotal()
                });
            }
            recalcTotalsFooter();
        } catch (Exception ex) { error("Error cargando movimientos: " + ex.getMessage()); }
    }

    private void recalcTotalsFooter() {
        BigDecimal sIngC=BigDecimal.ZERO, sIngI=BigDecimal.ZERO, sIngT=BigDecimal.ZERO,
                   sEgrC=BigDecimal.ZERO, sEgrI=BigDecimal.ZERO, sEgrT=BigDecimal.ZERO;
        for (int r=0; r<model.getRowCount(); r++) {
            sIngC = sIngC.add(bd(String.valueOf(model.getValueAt(r,3))));
            sIngI = sIngI.add(bd(String.valueOf(model.getValueAt(r,5))));
            sIngT = sIngT.add(bd(String.valueOf(model.getValueAt(r,6))));
            sEgrC = sEgrC.add(bd(String.valueOf(model.getValueAt(r,7))));
            sEgrI = sEgrI.add(bd(String.valueOf(model.getValueAt(r,8))));
            sEgrT = sEgrT.add(bd(String.valueOf(model.getValueAt(r,9))));
        }
        lbSumIngCosto.setText(fmt(sIngC));
        lbSumIngIva.setText(fmt(sIngI));
        lbSumIngTotal.setText(fmt(sIngT));
        lbSumEgrCosto.setText(fmt(sEgrC));
        lbSumEgrIva.setText(fmt(sEgrI));
        lbSumEgrTotal.setText(fmt(sEgrT));
    }

    private void refreshIngresosLavadoDelDia() {
        try {
            java.math.BigDecimal s = ingresoLavadoDao.sumByDate(getFecha());
            lbIngresosLavadoDia.setText(fmt(s));
        } catch (Exception ex) { error("No se pudo leer ingresos de lavados del día: " + ex.getMessage()); }
    }

    private void fillFromSelection() {
        int i = table.getSelectedRow();
        if (i < 0) return;
        txtId.setText(String.valueOf(model.getValueAt(i,0)));
        txtDesc.setText(String.valueOf(model.getValueAt(i,1)));
        txtProv.setText(String.valueOf(model.getValueAt(i,2)));
        txtIngCosto.setText(val(model.getValueAt(i,3)));
        txtIngPct.setText(val(model.getValueAt(i,4)));
        txtIngIva.setText(val(model.getValueAt(i,5)));
        txtIngTotal.setText(val(model.getValueAt(i,6)));
        txtEgrCosto.setText(val(model.getValueAt(i,7)));
        txtEgrIva.setText(val(model.getValueAt(i,8)));
        txtEgrTotal.setText(val(model.getValueAt(i,9)));
    }
    private String val(Object o){ return o==null? "" : o.toString(); }

    private void clearForm() {
        txtId.setText("");
        spFecha.setValue(Date.valueOf(LocalDate.now()));
        txtDesc.setText(""); txtProv.setText("");
        txtIngCosto.setText(""); txtIngPct.setText("12");
        txtIngIva.setText(""); txtIngTotal.setText("");
        txtEgrCosto.setText(""); txtEgrIva.setText(""); txtEgrTotal.setText("");
        table.clearSelection();
    }

    private void save() {
        try {
            if (txtDesc.getText().trim().isEmpty()) { warn("Ingrese la descripción."); return; }
            DailyMovement m = buildFromForm(null);
            int id = dao.insert(m);
            info("Movimiento creado (Id " + id + ").");
            clearForm(); loadTable(); refreshIngresosLavadoDelDia();
        } catch (Exception ex) { error("No se pudo crear: " + ex.getMessage()); }
    }

    private void update() {
        if (txtId.getText().isEmpty()) { warn("Seleccione un registro."); return; }
        try {
            DailyMovement m = buildFromForm(Integer.valueOf(txtId.getText()));
            if (dao.update(m)) {
                info("Movimiento actualizado.");
                clearForm(); loadTable(); refreshIngresosLavadoDelDia();
            }
        } catch (Exception ex) { error("No se pudo actualizar: " + ex.getMessage()); }
    }

    private void deleteSel() {
        if (txtId.getText().isEmpty()) { warn("Seleccione un registro."); return; }
        int r = JOptionPane.showConfirmDialog(this, "¿Eliminar el registro seleccionado?", "Confirmación",
                JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        try {
            if (dao.delete(Integer.parseInt(txtId.getText()))) {
                info("Registro eliminado.");
                clearForm(); loadTable(); refreshIngresosLavadoDelDia();
            }
        } catch (Exception ex) { error("No se pudo eliminar: " + ex.getMessage()); }
    }

    private DailyMovement buildFromForm(Integer id) {
        BigDecimal ingCosto = bd(txtIngCosto.getText());
        BigDecimal pct = bd(txtIngPct.getText());
        BigDecimal ingIva = ingCosto.multiply(pct).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal ingTotal = ingCosto.add(ingIva);

        BigDecimal egrCosto = bd(txtEgrCosto.getText());
        // Si el IVA de egreso es porcentaje variable, agrega un campo; por ahora 12% fijo:
        BigDecimal egrIva = egrCosto.multiply(new BigDecimal("12")).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal egrTotal = egrCosto.add(egrIva);

        return new DailyMovement(
            id, getFecha(), txtDesc.getText().trim(), txtProv.getText().trim(),
            ingCosto, pct, ingIva, ingTotal,
            egrCosto, egrIva, egrTotal
        );
    }

    private void info(String m){ JOptionPane.showMessageDialog(this, m, "Info", JOptionPane.INFORMATION_MESSAGE); }
    private void warn(String m){ JOptionPane.showMessageDialog(this, m, "Atención", JOptionPane.WARNING_MESSAGE); }
    private void error(String m){ JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE); }
}

package Forms;

import ConexionBD.DB;
import com.toedter.calendar.JDateChooser;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.*;
import java.text.DecimalFormat;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.table.DefaultTableCellRenderer;

public class IncomeWashForm extends javax.swing.JInternalFrame {

    // === Controles ===
    // Registro (CRUD)
    private JDateChooser dcFecha;                // Fecha del registro
    private JCheckBox chkBloquearFecha;          // Bloquear calendario con la fecha actual seleccionada
    private JTextField txtCliente;               // Cliente con autocompletar
    private JTextField txtCodigo;
    private JFormattedTextField txtValor;
    private JComboBox<String> cboHora;           // Hora (HH)
    private JComboBox<String> cboMin;            // Minuto (mm)
    private JComboBox<ComboItem> cboTipoLavado;  // Tipo de lavado (CRUD)

    // Búsqueda / Filtros
    private JDateChooser dcDesde;     // Filtro: fecha desde
    private JDateChooser dcHasta;     // Filtro: fecha hasta
    private JTextField txtBuscarCodigo; // Filtro por código
    private JLabel lblTotalRango;

    // Tabla
    private JTable tbl;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    // Botones CRUD
    private JButton btnNuevo, btnGuardar, btnActualizar, btnEliminar;

    // Track del id seleccionado para Update/Delete
    private Long selectedId = null;

    // Autocompletar Cliente
    private JPopupMenu clientePopup;
    private JList<String> clienteList;
    private DefaultListModel<String> clienteListModel;
    private final List<String> clienteSugerencias = new ArrayList<>();

    public IncomeWashForm() {
        initComponents();
        configurarTabla();
        cargarTiposLavado();
        cargarSugerenciasClienteDB();
        setRangoHoy();
        cargarDatosAsync();
    }

    private void initComponents() {
        setTitle("Ingresos por lavado (día)");
        setClosable(true);
        setIconifiable(true);
        setMaximizable(true);

        // === Controles REGISTRO (CRUD) ===
        dcFecha = new JDateChooser();
        dcFecha.setDateFormatString("yyyy-MM-dd");
        chkBloquearFecha = new JCheckBox("Bloquear fecha");
        txtCliente = new JTextField(18);
        txtCodigo = new JTextField(12);
        txtValor = new JFormattedTextField(new DecimalFormat("#,##0.00"));
        cboTipoLavado = new JComboBox<>();

        // Combos de hora/minuto (24h)
        cboHora = new JComboBox<>(build00toNN(23));
        cboMin = new JComboBox<>(build00toNN(59));
        LocalTime now = LocalTime.now();
        cboHora.setSelectedItem(String.format("%02d", now.getHour()));
        cboMin.setSelectedItem(String.format("%02d", now.getMinute()));

        // === Autocompletar Cliente (INICIALIZACIÓN COMPLETA ANTES DE LISTENERS) ===
        clientePopup = new JPopupMenu();
        clienteListModel = new DefaultListModel<>();
        clienteList = new JList<>(clienteListModel);
        clienteList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clienteList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    aceptarSugerenciaCliente();
                }
            }
        });
        clienteList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    aceptarSugerenciaCliente();
                }
            }
        });
        clienteList.setFocusable(false); // ¡Clave! que no robe el foco del textbox
        clientePopup.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        clientePopup.setFocusable(false); // evita que el popup capture el foco del teclado
        clientePopup.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                SwingUtilities.invokeLater(() -> txtCliente.requestFocusInWindow());
            }

            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {
            }

            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {
            }
        });
        JScrollPane spList = new JScrollPane(clienteList);
        spList.setPreferredSize(new Dimension(240, 140));
        clientePopup.add(spList);

        // Listeners del campo Cliente (después de inicializar popup/list)
        txtCliente.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                actualizarPopupCliente();
            }

            public void removeUpdate(DocumentEvent e) {
                actualizarPopupCliente();
            }

            public void changedUpdate(DocumentEvent e) {
                actualizarPopupCliente();
            }
        });
        // Navegación dentro del popup con flechas/enter
        txtCliente.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (clientePopup != null && clientePopup.isVisible() && clienteList != null) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        int idx = Math.max(clienteList.getSelectedIndex(), 0);
                        clienteList.setSelectedIndex(Math.min(idx + 1, clienteListModel.getSize() - 1));
                        clienteList.ensureIndexIsVisible(clienteList.getSelectedIndex());
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                        int idx = Math.max(clienteList.getSelectedIndex(), 0);
                        clienteList.setSelectedIndex(Math.max(idx - 1, 0));
                        clienteList.ensureIndexIsVisible(clienteList.getSelectedIndex());
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        aceptarSugerenciaCliente();
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                        clientePopup.setVisible(false);
                    }
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                // Refiltrar en cada tecla (letra/dígito/espacio/borrado)
                int code = e.getKeyCode();
                if (Character.isLetterOrDigit(e.getKeyChar()) || code == KeyEvent.VK_SPACE || code == KeyEvent.VK_BACK_SPACE || code == KeyEvent.VK_DELETE) {
                    actualizarPopupCliente();
                }
            }
        });
        // ENTER en el propio textbox también acepta la sugerencia seleccionada
        txtCliente.addActionListener(e -> aceptarSugerenciaCliente());

        // === Acciones del checkbox de bloqueo de fecha ===
        chkBloquearFecha.addActionListener(e -> toggleBloqueoFecha());

        // === Controles BÚSQUEDA/FILTROS ===
        dcDesde = new JDateChooser();
        dcDesde.setDateFormatString("yyyy-MM-dd");
        dcHasta = new JDateChooser();
        dcHasta.setDateFormatString("yyyy-MM-dd");
        txtBuscarCodigo = new JTextField(12);
        lblTotalRango = new JLabel("Total: $0.00");

        JButton btnFiltrar = new JButton("Filtrar");

        // === Botones CRUD ===
        btnNuevo = new JButton("Nuevo");
        btnGuardar = new JButton("Guardar");
        btnActualizar = new JButton("Actualizar");
        btnEliminar = new JButton("Eliminar");

        // === Tabla ===
        model = new DefaultTableModel(new Object[]{
            "ID", "Fecha", "Cliente", "Código", "Valor", "Hora", "Tipo", "TipoID"
        }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0, 7 ->
                        Long.class; // ID, TipoID
                    case 4 ->
                        BigDecimal.class; // Valor
                    default ->
                        Object.class;
                };
            }
        };
        tbl = new JTable(model);
        tbl.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Ocultar columna TipoID
        TableColumn hidden = tbl.getColumnModel().getColumn(7);
        hidden.setMinWidth(0);
        hidden.setMaxWidth(0);
        hidden.setPreferredWidth(0);

        // === Listeners ===
        btnFiltrar.addActionListener(e -> cargarDatosAsync());
        btnNuevo.addActionListener(e -> limpiar());
        btnGuardar.addActionListener(e -> guardar());
        btnActualizar.addActionListener(e -> actualizar());
        btnEliminar.addActionListener(e -> eliminar());

        txtBuscarCodigo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                aplicarFiltroCodigo();
            }

            public void removeUpdate(DocumentEvent e) {
                aplicarFiltroCodigo();
            }

            public void changedUpdate(DocumentEvent e) {
                aplicarFiltroCodigo();
            }
        });

        tbl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = tbl.getSelectedRow();
                if (r >= 0) {
                    cargarFilaEnFormulario(tbl.convertRowIndexToModel(r));
                }
            }
        });

        // =============== LAYOUT ===============
        setLayout(new BorderLayout(10, 10));

        // 1) ARRIBA: Registro (izquierda) + Acciones CRUD (derecha)
        JPanel panelRegistro = new JPanel(new BorderLayout(10, 0));
        panelRegistro.setBorder(BorderFactory.createTitledBorder("Registro"));

        JPanel formReg = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(2, 4, 2, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;
        int r = 0;
        g.gridx = 0;
        g.gridy = r;
        formReg.add(new JLabel("Fecha:"), g);
        g.gridx = 1;
        formReg.add(dcFecha, g);
        g.gridx = 2;
        formReg.add(chkBloquearFecha, g);
        g.gridx = 3;
        formReg.add(new JLabel("Tipo:"), g);
        g.gridx = 4;
        formReg.add(cboTipoLavado, g);
        r++;
        g.gridx = 0;
        g.gridy = r;
        formReg.add(new JLabel("Cliente:"), g);
        g.gridx = 1;
        g.gridwidth = 2;
        formReg.add(txtCliente, g);
        g.gridwidth = 1;
        g.gridx = 3;
        formReg.add(new JLabel("Código:"), g);
        g.gridx = 4;
        formReg.add(txtCodigo, g);
        r++;
        g.gridx = 0;
        g.gridy = r;
        formReg.add(new JLabel("Valor:"), g);
        g.gridx = 1;
        formReg.add(txtValor, g);
        g.gridx = 2;
        formReg.add(new JLabel("Hora:"), g);
        JPanel pHora = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pHora.add(cboHora);
        pHora.add(new JLabel(":"));
        pHora.add(cboMin);
        g.gridx = 3;
        g.gridwidth = 2;
        formReg.add(pHora, g);
        g.gridwidth = 1;

        JPanel accionesCrud = new JPanel();
        accionesCrud.setLayout(new BoxLayout(accionesCrud, BoxLayout.Y_AXIS));
        accionesCrud.add(btnNuevo);
        accionesCrud.add(Box.createVerticalStrut(6));
        accionesCrud.add(btnGuardar);
        accionesCrud.add(Box.createVerticalStrut(6));
        accionesCrud.add(btnActualizar);
        accionesCrud.add(Box.createVerticalStrut(6));
        accionesCrud.add(btnEliminar);

        panelRegistro.add(formReg, BorderLayout.CENTER);
        panelRegistro.add(accionesCrud, BorderLayout.EAST);

        // 2) MEDIO: Búsqueda y filtros
        JPanel panelFiltros = new JPanel(new BorderLayout(10, 0));
        panelFiltros.setBorder(BorderFactory.createTitledBorder("Búsqueda y filtros"));

        JPanel filtrosLeft = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtrosLeft.add(new JLabel("Desde:"));
        filtrosLeft.add(dcDesde);
        filtrosLeft.add(new JLabel("Hasta:"));
        filtrosLeft.add(dcHasta);
        filtrosLeft.add(new JLabel("Código:"));
        filtrosLeft.add(txtBuscarCodigo);

// Botón HOY: coloca hoy en Desde/Hasta y filtra al instante
        filtrosLeft.add(new JButton(new AbstractAction("Filtrar") {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                cargarDatosAsync();
            }
        }));

        JPanel filtrosRight = new JPanel(new FlowLayout(FlowLayout.RIGHT));
// Sin botón "Sumar día/rango": el total se calcula automático
        filtrosRight.add(lblTotalRango);

        panelFiltros.add(filtrosLeft, BorderLayout.CENTER);
        panelFiltros.add(filtrosRight, BorderLayout.EAST);

        // 3) ABAJO: Tabla
        JScrollPane sp = new JScrollPane(tbl);

        // Ensamble final
        JPanel north = new JPanel();
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.add(panelRegistro);
        north.add(Box.createVerticalStrut(8));
        north.add(panelFiltros);

        add(north, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        pack();
    }

private void configurarTabla() {
    sorter = new TableRowSorter<>(model);
    tbl.setRowSorter(sorter);

    // Por defecto, fecha del CRUD = hoy
    dcFecha.setDate(java.sql.Date.valueOf(LocalDate.now()));

    // Centrar ENCABEZADOS
    javax.swing.table.DefaultTableCellRenderer headerRenderer =
            (javax.swing.table.DefaultTableCellRenderer) tbl.getTableHeader().getDefaultRenderer();
    headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);

    // Centrar celdas por defecto
    javax.swing.table.DefaultTableCellRenderer center = new javax.swing.table.DefaultTableCellRenderer();
    center.setHorizontalAlignment(SwingConstants.CENTER);
    for (int i = 0; i < tbl.getColumnCount(); i++) {
        tbl.getColumnModel().getColumn(i).setCellRenderer(center);
    }

    // Excepciones alineadas a la izquierda: Cliente (2) y Tipo (6)
    javax.swing.table.DefaultTableCellRenderer left = new javax.swing.table.DefaultTableCellRenderer();
    left.setHorizontalAlignment(SwingConstants.LEFT);
    tbl.getColumnModel().getColumn(2).setCellRenderer(left); // Cliente
    tbl.getColumnModel().getColumn(6).setCellRenderer(left); // Tipo
}


    private void toggleBloqueoFecha() {
        java.util.Date fechaSel = dcFecha.getDate();
        if (chkBloquearFecha.isSelected()) {
            if (fechaSel == null) {
                fechaSel = java.sql.Date.valueOf(LocalDate.now());
            }
            // Bloquear calendario exactamente en la fecha actual seleccionada
            dcFecha.setDate(fechaSel);
            dcFecha.setMinSelectableDate(fechaSel);
            dcFecha.setMaxSelectableDate(fechaSel);
            try {
                java.awt.Component editor = dcFecha.getDateEditor().getUiComponent();
                if (editor instanceof JTextField tf) {
                    tf.setEditable(false);
                }
            } catch (Exception ignore) {
            }
            try {
                dcFecha.getCalendarButton().setEnabled(false);
            } catch (Exception ignore) {
            }
        } else {
            // Desbloquear calendario (sin límites)
            dcFecha.setMinSelectableDate(null);
            dcFecha.setMaxSelectableDate(null);
            try {
                java.awt.Component editor = dcFecha.getDateEditor().getUiComponent();
                if (editor instanceof JTextField tf) {
                    tf.setEditable(true);
                }
            } catch (Exception ignore) {
            }
            try {
                dcFecha.getCalendarButton().setEnabled(true);
            } catch (Exception ignore) {
            }
        }
    }

    private void setRangoHoy() {
        java.util.Date hoy = java.sql.Date.valueOf(LocalDate.now());
        dcDesde.setDate(hoy);
        dcHasta.setDate(hoy);
    }

    private void cargarTiposLavado() {
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement("SELECT id, nombre FROM public.tipos_lavado ORDER BY nombre"); ResultSet rs = ps.executeQuery()) {
            DefaultComboBoxModel<ComboItem> m = new DefaultComboBoxModel<>();
            m.addElement(new ComboItem(null, "(Seleccione)"));
            while (rs.next()) {
                m.addElement(new ComboItem(rs.getInt("id"), rs.getString("nombre")));
            }
            cboTipoLavado.setModel(m);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cargando tipos: " + ex.getMessage());
        }
    }

    private void cargarSugerenciasClienteDB() {
        // Carga nombres de clientes desde ingresos_lavado (si existe la columna)
        String sql = "SELECT DISTINCT cliente FROM public.ingresos_lavado WHERE cliente IS NOT NULL AND cliente<>'' ORDER BY cliente LIMIT 200";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            clienteSugerencias.clear();
            while (rs.next()) {
                clienteSugerencias.add(rs.getString(1));
            }
        } catch (Exception ignore) {
            /* columna cliente puede no existir aún */ }
    }

    private void actualizarPopupCliente() {
        String q = txtCliente.getText();
        if (q == null || q.isBlank()) {
            if (clientePopup != null) {
                clientePopup.setVisible(false);
            }
            return;
        }
        String qLow = q.toLowerCase();
        List<String> starts = clienteSugerencias.stream()
                .filter(s -> s != null && s.toLowerCase().startsWith(qLow))
                .limit(10).collect(Collectors.toList());
        if (starts.isEmpty()) {
            // fallback: contiene
            starts = clienteSugerencias.stream()
                    .filter(s -> s != null && s.toLowerCase().contains(qLow))
                    .limit(10).collect(Collectors.toList());
        }
        if (clienteListModel == null) {
            return; // safety
        }
        clienteListModel.clear();
        for (String s : starts) {
            clienteListModel.addElement(s);
        }
        if (clienteListModel.isEmpty()) {
            if (clientePopup != null) {
                clientePopup.setVisible(false);
            }
            return;
        }
        if (clienteList != null) {
            clienteList.setSelectedIndex(0);
        }
        if (clienteList != null) {
            clienteList.revalidate();
            clienteList.repaint();
        }
        if (clientePopup != null) {
            clientePopup.revalidate();
            clientePopup.repaint();
        }
        // Mostrar/Reposicionar el popup y mantener el foco en el textbox
        SwingUtilities.invokeLater(() -> {
            if (clientePopup == null) {
                return;
            }
            clientePopup.setPreferredSize(new Dimension(txtCliente.getWidth(), 140));
            clientePopup.show(txtCliente, 0, txtCliente.getHeight());
            txtCliente.requestFocusInWindow();
        });
    }

    private void aceptarSugerenciaCliente() {
        // Safeties para evitar NPE y estados inconsistentes
        if (clientePopup == null || clienteList == null) {
            return;
        }
        if (!clientePopup.isVisible()) {
            return;
        }

        ListModel<String> m = clienteList.getModel();
        if (m == null || m.getSize() == 0) {
            clientePopup.setVisible(false);
            return;
        }

        int idx = clienteList.getSelectedIndex();
        if (idx < 0) {
            idx = 0;
        }

        String sel = m.getElementAt(idx);
        if (sel != null) {
            txtCliente.setText(sel);
            txtCliente.setCaretPosition(sel.length()); // opcional: coloca el cursor al final
        }

        clientePopup.setVisible(false);
        SwingUtilities.invokeLater(() -> txtCliente.requestFocusInWindow());
    }

    private LocalDate getDesde() {
        java.util.Date d = dcDesde.getDate();
        return d == null ? LocalDate.now() : new java.sql.Date(d.getTime()).toLocalDate();
    }

    private LocalDate getHasta() {
        java.util.Date d = dcHasta.getDate();
        return d == null ? LocalDate.now() : new java.sql.Date(d.getTime()).toLocalDate();
    }

    private LocalDate getFechaCrud() {
        java.util.Date d = dcFecha.getDate();
        return d == null ? LocalDate.now() : new java.sql.Date(d.getTime()).toLocalDate();
    }

    private BigDecimal parseValor() throws ParseException {
        if (txtValor.getValue() == null) {
            return BigDecimal.ZERO;
        }
        String raw = txtValor.getValue().toString().replace(",", "").trim();
        if (raw.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(raw);
    }

    private LocalTime horaSeleccionada() {
        String hh = (String) cboHora.getSelectedItem();
        String mm = (String) cboMin.getSelectedItem();
        if (hh == null) {
            hh = "00";
        }
        if (mm == null) {
            mm = "00";
        }
        return LocalTime.of(Integer.parseInt(hh), Integer.parseInt(mm));
    }

    // === Carga asíncrona de la tabla ===
    private void cargarDatosAsync() {
        LocalDate desde = getDesde();
        LocalDate hasta = getHasta();
        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                return consultarRango(desde, hasta);
            }

            @Override
            protected void done() {
                try {
                    List<Object[]> data = get();
                    model.setRowCount(0);
                    for (Object[] row : data) {
                        model.addRow(row);
                    }
                    aplicarFiltroCodigo();     // aplica filtro por código si hay texto
                    actualizarTotalVisible();  // asegura total correcto tras cargar
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(IncomeWashForm.this, "Error cargando datos: " + ex.getMessage());
                }
            }

        }.execute();
    }

    private List<Object[]> consultarRango(LocalDate desde, LocalDate hasta) throws SQLException {
        String sql = "SELECT i.id, i.fecha, i.cliente, i.codigo, i.valor, i.hora, COALESCE(t.nombre,'(Sin tipo)') AS tipo, i.tipo_lavado_id "
                + "FROM public.ingresos_lavado i "
                + "LEFT JOIN public.tipos_lavado t ON t.id = i.tipo_lavado_id "
                + "WHERE i.fecha BETWEEN ? AND ? ORDER BY i.fecha, i.hora, i.id";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            List<Object[]> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new Object[]{
                        rs.getLong("id"),
                        rs.getDate("fecha").toLocalDate(),
                        rs.getString("cliente"),
                        rs.getString("codigo"),
                        rs.getBigDecimal("valor"),
                        rs.getTime("hora").toLocalTime(),
                        rs.getString("tipo"),
                        rs.getObject("tipo_lavado_id") == null ? null : rs.getLong("tipo_lavado_id")
                    });
                }
            }
            return out;
        }
    }

    private void aplicarFiltroCodigo() {
        String q = txtBuscarCodigo.getText();
        if (q == null || q.isBlank()) {
            sorter.setRowFilter(null);
            actualizarTotalVisible();
            return;
        }
        sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 3));
        actualizarTotalVisible();
    }

//    private void sumarRango() {
//        String sql = "SELECT COALESCE(SUM(valor),0) AS total FROM public.ingresos_lavado WHERE fecha BETWEEN ? AND ?";
//        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
//            ps.setDate(1, Date.valueOf(getDesde()));
//            ps.setDate(2, Date.valueOf(getHasta()));
//            try (ResultSet rs = ps.executeQuery()) {
//                if (rs.next()) {
//                    BigDecimal total = rs.getBigDecimal("total");
//                    lblTotalRango.setText(String.format("Total: $%,.2f", total));
//                }
//            }
//        } catch (Exception ex) {
//            JOptionPane.showMessageDialog(this, "Error sumando: " + ex.getMessage());
//        }
//    }
    // === CRUD ===
    private void limpiar() {
        selectedId = null;
        dcFecha.setDate(java.sql.Date.valueOf(LocalDate.now()));
        // si está bloqueado, ajustar límites a la fecha actual
        if (chkBloquearFecha.isSelected()) {
            toggleBloqueoFecha();
        }
        txtCliente.setText("");
        txtCodigo.setText("");
        txtValor.setValue(null);
        LocalTime now = LocalTime.now();
        cboHora.setSelectedItem(String.format("%02d", now.getHour()));
        cboMin.setSelectedItem(String.format("%02d", now.getMinute()));
        if (cboTipoLavado.getItemCount() > 0) {
            cboTipoLavado.setSelectedIndex(0);
        }
        tbl.clearSelection();
        if (clientePopup != null) {
            clientePopup.setVisible(false);
        }
    }

    private void guardar() {
        String sql = "INSERT INTO public.ingresos_lavado(fecha, cliente, codigo, valor, hora, tipo_lavado_id) VALUES (?,?,?,?,?,?) RETURNING id";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(getFechaCrud()));
            ps.setString(2, txtCliente.getText().trim());
            ps.setString(3, txtCodigo.getText().trim());
            ps.setBigDecimal(4, parseValor());
            ps.setTime(5, Time.valueOf(horaSeleccionada()));
            ComboItem it = (ComboItem) cboTipoLavado.getSelectedItem();
            if (it == null || it.id == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, it.id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    selectedId = rs.getLong(1);
                }
            }
            cargarDatosAsync();
            agregarClienteASugerencias(txtCliente.getText().trim());
            limpiar();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar: " + ex.getMessage());
        }
    }

    private void actualizar() {
        if (selectedId == null) {
            JOptionPane.showMessageDialog(this, "Selecciona una fila para actualizar");
            return;
        }
        String sql = "UPDATE public.ingresos_lavado SET fecha=?, cliente=?, codigo=?, valor=?, hora=?, tipo_lavado_id=? WHERE id=?";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(getFechaCrud()));
            ps.setString(2, txtCliente.getText().trim());
            ps.setString(3, txtCodigo.getText().trim());
            ps.setBigDecimal(4, parseValor());
            ps.setTime(5, Time.valueOf(horaSeleccionada()));
            ComboItem it = (ComboItem) cboTipoLavado.getSelectedItem();
            if (it == null || it.id == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, it.id);
            }
            ps.setLong(7, selectedId);
            ps.executeUpdate();
            cargarDatosAsync();
            agregarClienteASugerencias(txtCliente.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo actualizar: " + ex.getMessage());
        }
    }

    private void eliminar() {
        if (selectedId == null) {
            JOptionPane.showMessageDialog(this, "Selecciona una fila para eliminar");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar registro?", "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        String sql = "DELETE FROM public.ingresos_lavado WHERE id=?";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, selectedId);
            ps.executeUpdate();
            cargarDatosAsync();
            limpiar();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo eliminar: " + ex.getMessage());
        }
    }

    private void cargarFilaEnFormulario(int modelRow) {
        selectedId = (Long) model.getValueAt(modelRow, 0);
        java.time.LocalDate f = (java.time.LocalDate) model.getValueAt(modelRow, 1);
        String cliente = String.valueOf(model.getValueAt(modelRow, 2));
        String codigo = String.valueOf(model.getValueAt(modelRow, 3));
        BigDecimal valor = (BigDecimal) model.getValueAt(modelRow, 4);
        java.time.LocalTime hora = (java.time.LocalTime) model.getValueAt(modelRow, 5);
        Object tipoIdObj = model.getValueAt(modelRow, 7);
        Integer tipoId = (tipoIdObj == null) ? null : ((Long) tipoIdObj).intValue();

        dcFecha.setDate(java.sql.Date.valueOf(f));
        txtCliente.setText(cliente);
        txtCodigo.setText(codigo);
        txtValor.setValue(valor);
        cboHora.setSelectedItem(String.format("%02d", hora.getHour()));
        cboMin.setSelectedItem(String.format("%02d", hora.getMinute()));

        // Seleccionar en combo
        int count = cboTipoLavado.getItemCount();
        for (int i = 0; i < count; i++) {
            ComboItem it = cboTipoLavado.getItemAt(i);
            if ((it.id == null && tipoId == null) || (it.id != null && tipoId != null && it.id.equals(tipoId))) {
                cboTipoLavado.setSelectedIndex(i);
                break;
            }
        }
    }

    private void agregarClienteASugerencias(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return;
        }
        if (!clienteSugerencias.contains(nombre)) {
            clienteSugerencias.add(nombre);
        }
    }

    private void actualizarTotalVisible() {
        BigDecimal total = BigDecimal.ZERO;
        try {
            int viewRows = tbl.getRowCount();
            for (int i = 0; i < viewRows; i++) {
                int mi = tbl.convertRowIndexToModel(i);
                Object v = model.getValueAt(mi, 4); // Columna 'Valor'
                if (v instanceof BigDecimal bd) {
                    total = total.add(bd);
                } else if (v != null) {
                    try {
                        total = total.add(new BigDecimal(v.toString()));
                    } catch (Exception ignore) {
                    }
                }
            }
        } catch (Exception ignore) {
        }
        lblTotalRango.setText(String.format("Total: $%,.2f", total));
    }

    // === Helpers ===
    private static String[] build00toNN(int max) {
        String[] arr = new String[max + 1];
        for (int i = 0; i <= max; i++) {
            arr[i] = String.format("%02d", i);
        }
        return arr;
    }

    // === Clase auxiliar interna para el combo (sin crear archivos nuevos) ===
    private static class ComboItem {

        final Integer id;
        final String label;

        ComboItem(Integer id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}

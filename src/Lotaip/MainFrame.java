package Forms;

import javax.swing.*;
import java.awt.*;
import java.beans.PropertyVetoException;
import java.lang.reflect.Constructor;

public class MainFrame extends JFrame {
    private final String rol; // valores esperados: "ADMINISTRADOR" | "EMPLEADO"
    private JDesktopPane desktopPane;
    private JMenuBar menuBar;

    public MainFrame(String rol) {
        this.rol = rol == null ? "" : rol.trim();
        initComponents();
        aplicarPermisos();
    }

    private void initComponents() {
        setTitle("PROYECTO LOTAIP");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        desktopPane = new JDesktopPane();
        add(desktopPane, BorderLayout.CENTER);

        // ===== Menú =====
        menuBar = new JMenuBar();

        // Archivo
        JMenu mArchivo = new JMenu("Archivo");
        JMenuItem miSalir = new JMenuItem("Salir");
        miSalir.addActionListener(e -> System.exit(0));
        mArchivo.add(miSalir);

        // Ingresos
        JMenu mIngresos = new JMenu("Ingresos");
        JMenuItem miIncomeWash = new JMenuItem("Lavado por día");
        miIncomeWash.addActionListener(e -> abrirClase("Forms.IncomeWashForm", "Lavado por día"));
        mIngresos.add(miIncomeWash);

        // Egresos
        JMenu mEgresos = new JMenu("Egresos");
        JMenuItem miDailyMovements = new JMenuItem("Movimientos diarios");
        miDailyMovements.addActionListener(e -> abrirClase("Forms.DailyMovementsForm", "Movimientos diarios"));
        mEgresos.add(miDailyMovements);

        // Reportes (puede no existir aún)
        JMenuItem miReportes = new JMenuItem("Reportes");
        String claseReportes = classExists("Forms.ReportesForm") ? "Forms.ReportesForm"
                             : classExists("Forms.ReportsForm")  ? "Forms.ReportsForm"
                             : null;
        if (claseReportes == null) {
            miReportes.setEnabled(false);
            miReportes.setToolTipText("Módulo pendiente");
        } else {
            final String claseRepFinal = claseReportes;
            miReportes.addActionListener(e -> abrirClase(claseRepFinal, "Reportes"));
        }
        mEgresos.add(miReportes);

        // Configuration
        JMenu mConfig = new JMenu("Configuration");

        JMenuItem miWashType = new JMenuItem("Tipos de lavado");
        miWashType.addActionListener(e -> abrirClase("Forms.WashTypeCrudForm", "Tipos de lavado"));
        mConfig.add(miWashType);

        JMenuItem miUsuarios = new JMenuItem("Usuarios");
        miUsuarios.addActionListener(e -> abrirClase("Forms.UserCrudForm", "Usuarios"));
        mConfig.add(miUsuarios);

        // Proveedores (por hacer)
        JMenuItem miProveedores = new JMenuItem("Proveedores (por hacer)");
        String claseProveedores = classExists("Forms.ProveedoresForm") ? "Forms.ProveedoresForm"
                                   : classExists("Forms.ProvidersForm") ? "Forms.ProvidersForm"
                                   : null;
        if (claseProveedores == null) {
            miProveedores.setEnabled(false);
            miProveedores.setToolTipText("Módulo pendiente");
        } else {
            final String claseProvFinal = claseProveedores;
            miProveedores.addActionListener(e -> abrirClase(claseProvFinal, "Proveedores"));
        }
        mConfig.add(miProveedores);

        // Ensamble del menú
        menuBar.add(mArchivo);
        menuBar.add(mIngresos);
        menuBar.add(mEgresos);
        menuBar.add(mConfig);
        setJMenuBar(menuBar);

        setSize(1100, 700);
        setLocationRelativeTo(null);
    }

    private void aplicarPermisos() {
        boolean esAdmin = "ADMINISTRADOR".equalsIgnoreCase(rol) || "ADMIN".equalsIgnoreCase(rol);
        if (esAdmin) {
            setTitle(getTitle() + " — ADMINISTRADOR");
            if (getJMenuBar() != null) getJMenuBar().setVisible(true);
            // Admin elige desde el menú, no abrimos nada automáticamente
        } else {
            setTitle(getTitle() + " — EMPLEADO");
            if (getJMenuBar() != null) getJMenuBar().setVisible(false); // sin menús
            // Cierra frames abiertos y abre solo "Ingresos por lavado (día)"
            for (JInternalFrame fr : desktopPane.getAllFrames()) fr.dispose();
            abrirClase("Forms.IncomeWashForm", "Lavado por día");
        }
    }

    // ====== Abrir InternalFrame por nombre de clase ======
    private void abrirClase(String className, String tituloFallback) {
        // Si ya está abierto, enfoca
        for (JInternalFrame fr : desktopPane.getAllFrames()) {
            if (fr.getClass().getName().equals(className)) {
                enfocar(fr);
                return;
            }
        }
        // Instanciar por reflexión para no romper si cambian los nombres
        try {
            Class<?> clazz = Class.forName(className);
            if (!JInternalFrame.class.isAssignableFrom(clazz)) {
                JOptionPane.showMessageDialog(this,
                        "El módulo no es un formulario interno válido:\n" + className);
                return;
            }
            Constructor<?> ctor = clazz.getDeclaredConstructor();
            ctor.setAccessible(true);
            JInternalFrame frame = (JInternalFrame) ctor.newInstance();
            desktopPane.add(frame);
            frame.setVisible(true);
            enfocar(frame);
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this,
                    "Módulo no encontrado: " + tituloFallback);
        } catch (NoSuchMethodException e) {
            JOptionPane.showMessageDialog(this,
                    "El módulo no tiene constructor sin parámetros:\n" + className);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "No se pudo abrir el módulo:\n" + e.getMessage());
        }
    }

    private boolean classExists(String className) {
        try { Class.forName(className); return true; }
        catch (Throwable t) { return false; }
    }

    private void enfocar(JInternalFrame fr) {
        try {
            fr.setSelected(true);
            fr.toFront();
        } catch (PropertyVetoException ignored) {}
    }
}

package ConexionBD;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DailyMovementDAO {

    public List<DailyMovement> listByDate(Date fecha) throws SQLException {
        String sql = "SELECT id, fecha, descripcion, proveedor, " +
                     "ing_costo, ing_porcentaje, ing_iva, ing_total, " +
                     "egr_costo, egr_iva, egr_total " +
                     "FROM public.movimientos_diarios WHERE fecha = ? ORDER BY id";
        List<DailyMovement> out = new ArrayList<>();
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new DailyMovement(
                        rs.getInt("id"),
                        rs.getDate("fecha"),
                        rs.getString("descripcion"),
                        rs.getString("proveedor"),
                        rs.getBigDecimal("ing_costo"),
                        rs.getBigDecimal("ing_porcentaje"),
                        rs.getBigDecimal("ing_iva"),
                        rs.getBigDecimal("ing_total"),
                        rs.getBigDecimal("egr_costo"),
                        rs.getBigDecimal("egr_iva"),
                        rs.getBigDecimal("egr_total")
                    ));
                }
            }
        }
        return out;
    }

    public int insert(DailyMovement m) throws SQLException {
        String sql = "INSERT INTO public.movimientos_diarios " +
                "(fecha, descripcion, proveedor, ing_costo, ing_porcentaje, ing_iva, ing_total, " +
                " egr_costo, egr_iva, egr_total) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?) RETURNING id";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            int i=1;
            ps.setDate(i++, m.getFecha());
            ps.setString(i++, m.getDescripcion());
            ps.setString(i++, m.getProveedor());
            ps.setBigDecimal(i++, m.getIngCosto());
            ps.setBigDecimal(i++, m.getIngPorcentaje());
            ps.setBigDecimal(i++, m.getIngIva());
            ps.setBigDecimal(i++, m.getIngTotal());
            ps.setBigDecimal(i++, m.getEgrCosto());
            ps.setBigDecimal(i++, m.getEgrIva());
            ps.setBigDecimal(i++, m.getEgrTotal());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public boolean update(DailyMovement m) throws SQLException {
        String sql = "UPDATE public.movimientos_diarios SET descripcion=?, proveedor=?, " +
                "ing_costo=?, ing_porcentaje=?, ing_iva=?, ing_total=?, " +
                "egr_costo=?, egr_iva=?, egr_total=? WHERE id=?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            int i=1;
            ps.setString(i++, m.getDescripcion());
            ps.setString(i++, m.getProveedor());
            ps.setBigDecimal(i++, m.getIngCosto());
            ps.setBigDecimal(i++, m.getIngPorcentaje());
            ps.setBigDecimal(i++, m.getIngIva());
            ps.setBigDecimal(i++, m.getIngTotal());
            ps.setBigDecimal(i++, m.getEgrCosto());
            ps.setBigDecimal(i++, m.getEgrIva());
            ps.setBigDecimal(i++, m.getEgrTotal());
            ps.setInt(i, m.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM public.movimientos_diarios WHERE id=?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public static BigDecimal nz(BigDecimal v){ return v==null? BigDecimal.ZERO : v; }
}

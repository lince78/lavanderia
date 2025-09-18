package ConexionBD;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class IncomeWashDAO {

    public List<IncomeWash> listByDate(Date fecha) throws SQLException {
        String sql = "SELECT id, fecha, codigo, valor, hora FROM public.ingresos_lavado "
                + "WHERE fecha = ? ORDER BY hora, id";
        List<IncomeWash> out = new ArrayList<>();
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new IncomeWash(
                            rs.getInt("id"),
                            rs.getDate("fecha"),
                            rs.getString("codigo"),
                            rs.getBigDecimal("valor"),
                            rs.getTime("hora")
                    ));
                }
            }
        }
        return out;
    }

    public List<IncomeWash> list(Date fecha, String codigoLike) throws SQLException {
        String base = "SELECT id, fecha, codigo, valor, hora "
                + "FROM public.ingresos_lavado WHERE fecha = ? ";
        boolean filtraCodigo = codigoLike != null && !codigoLike.trim().isEmpty();
        String sql = base + (filtraCodigo ? " AND codigo ILIKE ? " : "") + " ORDER BY hora, id";

        List<IncomeWash> out = new ArrayList<>();
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, fecha);
            if (filtraCodigo) {
                ps.setString(2, "%" + codigoLike.trim() + "%");
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new IncomeWash(
                            rs.getInt("id"),
                            rs.getDate("fecha"),
                            rs.getString("codigo"),
                            rs.getBigDecimal("valor"),
                            rs.getTime("hora")
                    ));
                }
            }
        }
        return out;
    }

    public BigDecimal sumByDate(Date fecha) throws SQLException {
        String sql = "SELECT COALESCE(SUM(valor),0) FROM public.ingresos_lavado WHERE fecha = ?";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal(1);
                }
            }
        }
        return BigDecimal.ZERO;
    }

    public int insert(IncomeWash i) throws SQLException {
        String sql = "INSERT INTO public.ingresos_lavado (fecha, codigo, valor, hora) "
                + "VALUES (?,?,?,?) RETURNING id";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, i.getFecha());
            ps.setString(2, i.getCodigo());
            ps.setBigDecimal(3, i.getValor());
            ps.setTime(4, i.getHora());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public boolean update(IncomeWash i) throws SQLException {
        String sql = "UPDATE public.ingresos_lavado SET fecha=?, codigo=?, valor=?, hora=? WHERE id=?";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, i.getFecha());
            ps.setString(2, i.getCodigo());
            ps.setBigDecimal(3, i.getValor());
            ps.setTime(4, i.getHora());
            ps.setInt(5, i.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM public.ingresos_lavado WHERE id=?";
        try (Connection cn = DB.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}

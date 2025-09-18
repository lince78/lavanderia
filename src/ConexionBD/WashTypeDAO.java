package ConexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class WashTypeDAO {

    public List<WashType> listAll() throws SQLException {
        String sql = "SELECT id, nombre, estado FROM public.tipos_lavado ORDER BY nombre";
        List<WashType> out = new ArrayList<>();
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new WashType(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getBoolean("estado")
                ));
            }
        }
        return out;
    }

    public List<String> listActiveNames() throws SQLException {
        String sql = "SELECT nombre FROM public.tipos_lavado WHERE estado = true ORDER BY nombre";
        List<String> out = new ArrayList<>();
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(rs.getString(1));
        }
        return out;
    }

    public boolean existsByName(String nombre) throws SQLException {
        String sql = "SELECT 1 FROM public.tipos_lavado WHERE nombre = ?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int insert(WashType d) throws SQLException {
        String sql = "INSERT INTO public.tipos_lavado (nombre, estado) VALUES (?, ?) RETURNING id";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, d.getNombre());
            ps.setBoolean(2, d.isEstado());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public boolean update(WashType d) throws SQLException {
        String sql = "UPDATE public.tipos_lavado SET nombre = ?, estado = ? WHERE id = ?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, d.getNombre());
            ps.setBoolean(2, d.isEstado());
            ps.setInt(3, d.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM public.tipos_lavado WHERE id = ?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}

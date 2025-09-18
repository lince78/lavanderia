package ConexionBD;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    public List<User> listAll() throws SQLException {
        String sql = "SELECT id, usuario, contrasena, departamento, perfil, estado " +
                     "FROM public.usuarios ORDER BY id DESC";
        List<User> out = new ArrayList<>();
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new User(
                        rs.getInt("id"),
                        rs.getString("usuario"),
                        rs.getString("contrasena"),
                        rs.getString("departamento"),
                        rs.getString("perfil"),
                        rs.getBoolean("estado")
                ));
            }
        }
        return out;
    }

    public int insert(User u) throws SQLException {
        String sql = "INSERT INTO public.usuarios " +
                     "(usuario, contrasena, departamento, perfil, estado) " +
                     "VALUES (?,?,?,?,?) RETURNING id";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getUsuario());
            ps.setString(2, u.getContrasena());
            ps.setString(3, u.getDepartamento());
            ps.setString(4, u.getPerfil());
            ps.setBoolean(5, u.isEstado());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public boolean update(User u) throws SQLException {
        String sql = "UPDATE public.usuarios SET " +
                     "usuario = ?, contrasena = ?, departamento = ?, perfil = ?, estado = ? " +
                     "WHERE id = ?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, u.getUsuario());
            ps.setString(2, u.getContrasena());
            ps.setString(3, u.getDepartamento());
            ps.setString(4, u.getPerfil());
            ps.setBoolean(5, u.isEstado());
            ps.setInt(6, u.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM public.usuarios WHERE id = ?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<String> listUsernamesActive() throws SQLException {
        String sql = "SELECT usuario FROM public.usuarios WHERE estado = true ORDER BY usuario";
        List<String> out = new ArrayList<>();
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(rs.getString(1));
        }
        return out;
    }

    public User getByUsername(String username) throws SQLException {
        String sql = "SELECT id, usuario, contrasena, departamento, perfil, estado " +
                     "FROM public.usuarios WHERE usuario = ?";
        try (Connection cn = DB.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                            rs.getInt("id"),
                            rs.getString("usuario"),
                            rs.getString("contrasena"),
                            rs.getString("departamento"),
                            rs.getString("perfil"),
                            rs.getBoolean("estado")
                    );
                }
            }
        }
        return null;
    }
}

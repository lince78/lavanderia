package ConexionBD;

public class User {
    private Integer id;
    private String usuario;
    private String contrasena;
    private String departamento;
    private String perfil;
    private boolean estado;

    public User() {}

    public User(Integer id, String usuario, String contrasena, String departamento, String perfil, boolean estado) {
        this.id = id;
        this.usuario = usuario;
        this.contrasena = contrasena;
        this.departamento = departamento;
        this.perfil = perfil;
        this.estado = estado;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    public String getPerfil() { return perfil; }
    public void setPerfil(String perfil) { this.perfil = perfil; }

    public boolean isEstado() { return estado; }
    public void setEstado(boolean estado) { this.estado = estado; }
}

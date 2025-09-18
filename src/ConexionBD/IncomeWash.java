package ConexionBD;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;

public class IncomeWash {
    private Integer id;
    private Date fecha;
    private String codigo;
    private BigDecimal valor;
    private Time hora;

    public IncomeWash() {}
    public IncomeWash(Integer id, Date fecha, String codigo, BigDecimal valor, Time hora) {
        this.id = id; this.fecha = fecha; this.codigo = codigo; this.valor = valor; this.hora = hora;
    }
    public Integer getId() { return id; }            public void setId(Integer id) { this.id = id; }
    public Date getFecha() { return fecha; }         public void setFecha(Date fecha) { this.fecha = fecha; }
    public String getCodigo() { return codigo; }     public void setCodigo(String codigo) { this.codigo = codigo; }
    public BigDecimal getValor() { return valor; }   public void setValor(BigDecimal valor) { this.valor = valor; }
    public Time getHora() { return hora; }           public void setHora(Time hora) { this.hora = hora; }
}

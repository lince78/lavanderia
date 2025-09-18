package ConexionBD;

import java.math.BigDecimal;
import java.sql.Date;

public class DailyMovement {
    private Integer id;
    private Date fecha;
    private String descripcion;
    private String proveedor;

    private BigDecimal ingCosto;
    private BigDecimal ingPorcentaje; // % (ej. 12 = 12%)
    private BigDecimal ingIva;
    private BigDecimal ingTotal;

    private BigDecimal egrCosto;
    private BigDecimal egrIva;
    private BigDecimal egrTotal;

    public DailyMovement(){}

    public DailyMovement(Integer id, Date fecha, String descripcion, String proveedor,
                         BigDecimal ingCosto, BigDecimal ingPorcentaje, BigDecimal ingIva, BigDecimal ingTotal,
                         BigDecimal egrCosto, BigDecimal egrIva, BigDecimal egrTotal) {
        this.id = id; this.fecha = fecha; this.descripcion = descripcion; this.proveedor = proveedor;
        this.ingCosto = ingCosto; this.ingPorcentaje = ingPorcentaje; this.ingIva = ingIva; this.ingTotal = ingTotal;
        this.egrCosto = egrCosto; this.egrIva = egrIva; this.egrTotal = egrTotal;
    }

    // getters/setters (abreviados)
    public Integer getId() { return id; }                public void setId(Integer id) { this.id = id; }
    public Date getFecha() { return fecha; }             public void setFecha(Date fecha) { this.fecha = fecha; }
    public String getDescripcion() { return descripcion; } public void setDescripcion(String d) { this.descripcion = d; }
    public String getProveedor() { return proveedor; }   public void setProveedor(String p) { this.proveedor = p; }

    public BigDecimal getIngCosto() { return ingCosto; } public void setIngCosto(BigDecimal v) { this.ingCosto = v; }
    public BigDecimal getIngPorcentaje() { return ingPorcentaje; } public void setIngPorcentaje(BigDecimal v) { this.ingPorcentaje = v; }
    public BigDecimal getIngIva() { return ingIva; }     public void setIngIva(BigDecimal v) { this.ingIva = v; }
    public BigDecimal getIngTotal() { return ingTotal; } public void setIngTotal(BigDecimal v) { this.ingTotal = v; }

    public BigDecimal getEgrCosto() { return egrCosto; } public void setEgrCosto(BigDecimal v) { this.egrCosto = v; }
    public BigDecimal getEgrIva() { return egrIva; }     public void setEgrIva(BigDecimal v) { this.egrIva = v; }
    public BigDecimal getEgrTotal() { return egrTotal; } public void setEgrTotal(BigDecimal v) { this.egrTotal = v; }
}

package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity
@Table(name="configuracao")
public class Configuracao {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @Column(name="desconto_fidelidade_pct", nullable=false, precision=5, scale=2) private BigDecimal descontoFidelidadePct;
 public BigDecimal getDescontoFidelidadePct(){return descontoFidelidadePct;}
 public void setDescontoFidelidadePct(BigDecimal descontoFidelidadePct){this.descontoFidelidadePct=descontoFidelidadePct;}
 @Column(name="fidelidade_min_concluidos", nullable=false) private Integer fidelidadeMinConcluidos;
 public Integer getFidelidadeMinConcluidos(){return fidelidadeMinConcluidos;}
 public void setFidelidadeMinConcluidos(Integer fidelidadeMinConcluidos){this.fidelidadeMinConcluidos=fidelidadeMinConcluidos;}
 @Column(name="taxa_percentual", nullable=false, precision=5, scale=2) private BigDecimal taxaPercentual;
 public BigDecimal getTaxaPercentual(){return taxaPercentual;}
 public void setTaxaPercentual(BigDecimal taxaPercentual){this.taxaPercentual=taxaPercentual;}
 @Column(name="taxa_fixa", nullable=false, precision=12, scale=2) private BigDecimal taxaFixa;
 public BigDecimal getTaxaFixa(){return taxaFixa;}
 public void setTaxaFixa(BigDecimal taxaFixa){this.taxaFixa=taxaFixa;}
 @Column(name="intervalo_slot_min", nullable=false) private Integer intervaloSlotMin;
 public Integer getIntervaloSlotMin(){return intervaloSlotMin;}
 public void setIntervaloSlotMin(Integer intervaloSlotMin){this.intervaloSlotMin=intervaloSlotMin;}
}

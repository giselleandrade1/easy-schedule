package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
@Entity
@Table(name="agendamento")
public class Agendamento {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @ManyToOne(optional=false, fetch=FetchType.EAGER) @JoinColumn(name="cliente_id") private Cliente cliente;
 public Cliente getCliente(){return cliente;}
 public void setCliente(Cliente cliente){this.cliente=cliente;}
 @ManyToOne(optional=false, fetch=FetchType.EAGER) @JoinColumn(name="profissional_id") private Profissional profissional;
 public Profissional getProfissional(){return profissional;}
 public void setProfissional(Profissional profissional){this.profissional=profissional;}
 @ManyToOne(optional=false, fetch=FetchType.EAGER) @JoinColumn(name="servico_id") private Servico servico;
 public Servico getServico(){return servico;}
 public void setServico(Servico servico){this.servico=servico;}
 @Column(nullable=false) private LocalDate data;
 public LocalDate getData(){return data;}
 public void setData(LocalDate data){this.data=data;}
 @Column(nullable=false) private LocalTime inicio;
 public LocalTime getInicio(){return inicio;}
 public void setInicio(LocalTime inicio){this.inicio=inicio;}
 @Column(nullable=false) private LocalTime fim;
 public LocalTime getFim(){return fim;}
 public void setFim(LocalTime fim){this.fim=fim;}
 @Enumerated(EnumType.STRING) @Column(nullable=false) private StatusAgendamento status;
 public StatusAgendamento getStatus(){return status;}
 public void setStatus(StatusAgendamento status){this.status=status;}
 @Column(name="valor_bruto", nullable=false, precision=12, scale=2) private BigDecimal valorBruto;
 public BigDecimal getValorBruto(){return valorBruto;}
 public void setValorBruto(BigDecimal valorBruto){this.valorBruto=valorBruto;}
 @Column(nullable=false, precision=12, scale=2) private BigDecimal desconto;
 public BigDecimal getDesconto(){return desconto;}
 public void setDesconto(BigDecimal desconto){this.desconto=desconto;}
 @Column(nullable=false, precision=12, scale=2) private BigDecimal taxa;
 public BigDecimal getTaxa(){return taxa;}
 public void setTaxa(BigDecimal taxa){this.taxa=taxa;}
 @Column(name="valor_liquido", nullable=false, precision=12, scale=2) private BigDecimal valorLiquido;
 public BigDecimal getValorLiquido(){return valorLiquido;}
 public void setValorLiquido(BigDecimal valorLiquido){this.valorLiquido=valorLiquido;}
 @Column(nullable=false) private boolean pago;
 public boolean isPago(){return pago;}
 public void setPago(boolean pago){this.pago=pago;}
}

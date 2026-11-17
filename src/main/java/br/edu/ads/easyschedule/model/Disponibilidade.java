package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity
@Table(name="disponibilidade")
public class Disponibilidade {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @ManyToOne(optional=false) @JoinColumn(name="profissional_id") private Profissional profissional;
 public Profissional getProfissional(){return profissional;}
 public void setProfissional(Profissional profissional){this.profissional=profissional;}
 @Enumerated(EnumType.STRING) @Column(nullable=false) private DayOfWeek dia;
 public DayOfWeek getDia(){return dia;}
 public void setDia(DayOfWeek dia){this.dia=dia;}
 @Column(nullable=false) private LocalTime inicio;
 public LocalTime getInicio(){return inicio;}
 public void setInicio(LocalTime inicio){this.inicio=inicio;}
 @Column(nullable=false) private LocalTime fim;
 public LocalTime getFim(){return fim;}
 public void setFim(LocalTime fim){this.fim=fim;}
}

package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity
@Table(name="cliente")
public class Cliente {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @Column(nullable=false) private String nome;
 public String getNome(){return nome;}
 public void setNome(String nome){this.nome=nome;}
 @Column(nullable=false, unique=true) private String email;
 public String getEmail(){return email;}
 public void setEmail(String email){this.email=email;}
  private String telefone;
 public String getTelefone(){return telefone;}
 public void setTelefone(String telefone){this.telefone=telefone;}
}

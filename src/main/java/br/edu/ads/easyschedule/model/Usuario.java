package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity
@Table(name="usuario")
public class Usuario {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @Column(nullable=false, unique=true) private String email;
 public String getEmail(){return email;}
 public void setEmail(String email){this.email=email;}
 @Column(nullable=false) private String senha;
 public String getSenha(){return senha;}
 public void setSenha(String senha){this.senha=senha;}
 @Column(nullable=false) private String papel;
 public String getPapel(){return papel;}
 public void setPapel(String papel){this.papel=papel;}
}

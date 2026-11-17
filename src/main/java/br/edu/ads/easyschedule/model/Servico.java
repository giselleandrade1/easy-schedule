package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity
@Table(name="servico")
public class Servico {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @Column(nullable=false) private String nome;
 public String getNome(){return nome;}
 public void setNome(String nome){this.nome=nome;}
 @Column(length=1000) private String descricao;
 public String getDescricao(){return descricao;}
 public void setDescricao(String descricao){this.descricao=descricao;}
 @Column(nullable=false) private String categoria;
 public String getCategoria(){return categoria;}
 public void setCategoria(String categoria){this.categoria=categoria;}
 @Column(name="duracao_min", nullable=false) private Integer duracaoMin;
 public Integer getDuracaoMin(){return duracaoMin;}
 public void setDuracaoMin(Integer duracaoMin){this.duracaoMin=duracaoMin;}
 @Column(nullable=false, precision=12, scale=2) private BigDecimal preco;
 public BigDecimal getPreco(){return preco;}
 public void setPreco(BigDecimal preco){this.preco=preco;}
 @Column(nullable=false) private boolean ativo;
 public boolean isAtivo(){return ativo;}
 public void setAtivo(boolean ativo){this.ativo=ativo;}
}

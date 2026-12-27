package br.edu.ads.easyschedule.model;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
@Entity
@Table(name="profissional")
public class Profissional {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 public Long getId(){return id;}
 public void setId(Long id){this.id=id;}
 @Column(nullable=false) private String nome;
 public String getNome(){return nome;}
 public void setNome(String nome){this.nome=nome;}
 @Column(nullable=false, unique=true) private String email;
 public String getEmail(){return email;}
 public void setEmail(String email){this.email=email;}
 @Column(nullable=false) private String especialidade;
 public String getEspecialidade(){return especialidade;}
 public void setEspecialidade(String especialidade){this.especialidade=especialidade;}
 @ManyToMany(fetch=FetchType.LAZY) @JoinTable(name="profissional_servico", joinColumns=@JoinColumn(name="profissional_id"), inverseJoinColumns=@JoinColumn(name="servico_id")) private Set<Servico> servicos = new HashSet<>();
 public Set<Servico> getServicos(){return servicos;}
 public void setServicos(Set<Servico> servicos){this.servicos=servicos;}
 @OneToMany(mappedBy="profissional", cascade=CascadeType.ALL, orphanRemoval=true, fetch=FetchType.LAZY) private List<Disponibilidade> disponibilidades = new ArrayList<>();
 public List<Disponibilidade> getDisponibilidades(){return disponibilidades;}
 public void setDisponibilidades(List<Disponibilidade> disponibilidades){this.disponibilidades=disponibilidades;}
}

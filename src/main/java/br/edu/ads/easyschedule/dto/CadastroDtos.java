package br.edu.ads.easyschedule.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
public final class CadastroDtos {
 private CadastroDtos() {}
 public record ClienteForm(@NotBlank @Size(max=255) String nome, @NotBlank @Email @Size(max=255) String email, @Size(max=255) String telefone) {}
 public record ProfissionalForm(@NotBlank @Size(max=255) String nome, @NotBlank @Email @Size(max=255) String email, @NotBlank @Size(max=255) String especialidade, @NotEmpty Set<Long> servicoIds, @NotBlank @Size(min=12,max=72) String senha) {}
 public record ServicoForm(@NotBlank @Size(max=255) String nome, @Size(max=1000) String descricao, @NotBlank @Size(max=255) String categoria, @NotNull @Min(1) @Max(720) Integer duracaoMin, @NotNull @DecimalMin("0.01") @DecimalMax("9999999") @Digits(integer=7,fraction=2) BigDecimal preco, boolean ativo) {}
 public record DisponibilidadeForm(@NotNull Long profissionalId, @NotNull DayOfWeek dia, @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) LocalTime inicio, @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) LocalTime fim) {}
 public record ConfiguracaoForm(@NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal descontoFidelidadePct, @NotNull @Min(1) Integer fidelidadeMinConcluidos, @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal taxaPercentual, @NotNull @DecimalMin("0") @DecimalMax("9999999") @Digits(integer=7,fraction=2) BigDecimal taxaFixa, @NotNull @Min(1) @Max(120) Integer intervaloSlotMin) {}
}

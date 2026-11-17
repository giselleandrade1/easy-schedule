package br.edu.ads.easyschedule.dto;
import jakarta.validation.constraints.*;
import java.time.*;
import org.springframework.format.annotation.DateTimeFormat;
public record AgendamentoRequest(@NotNull Long clienteId, @NotNull Long profissionalId,
 @NotNull Long servicoId, @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate data,
 @NotNull @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) LocalTime inicio) {}

package com.financialbeacon.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class MetasDTOs {

    private MetasDTOs() {}

    /** Crear una meta. El usuario sale del token, no del cuerpo. */
    public record MetaRequest(
            @NotBlank(message = "Escribe para qué estás ahorrando")
            @Size(max = 80, message = "El nombre de la meta es demasiado largo")
            String nombre,
            @NotNull(message = "El monto de la meta es obligatorio")
            @DecimalMin(value = "1", message = "El monto de la meta debe ser mayor que cero")
            @Digits(integer = 12, fraction = 2, message = "El monto de la meta no es válido")
            BigDecimal montoObjetivo,
            LocalDate fechaLimite,
            @Size(max = 16, message = "El ícono no es válido")
            String icono) {}

    /** Aportar a una meta o retirar de ella. La fecha es opcional (por defecto, hoy). */
    public record MontoRequest(
            @NotNull(message = "El monto es obligatorio")
            @DecimalMin(value = "1", message = "El monto debe ser mayor que cero")
            @Digits(integer = 12, fraction = 2, message = "El monto no es válido")
            BigDecimal monto,
            LocalDate fecha) {}

    public record MetaDTO(
            Long id,
            String nombre,
            String icono,
            BigDecimal montoObjetivo,
            BigDecimal ahorrado,
            BigDecimal falta,
            int porcentaje,
            LocalDate fechaLimite,
            boolean cumplida,
            BigDecimal aporteMensualSugerido) {}

    public record MetasResumenDTO(
            List<MetaDTO> metas,
            BigDecimal ahorroEstimadoMes,
            BigDecimal aportesDelMes,
            BigDecimal libreEsteMes,
            BigDecimal totalAhorradoEnMetas) {}
}

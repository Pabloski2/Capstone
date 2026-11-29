package com.financialbeacon.service;

import com.financialbeacon.dto.MetasDTOs.MetaDTO;
import com.financialbeacon.model.MetaAhorro;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetasServiceTest {

    private static MetaAhorro meta(String objetivo, String ahorrado, LocalDate fechaLimite) {
        MetaAhorro m = new MetaAhorro();
        m.setId(1L);
        m.setNombre("Vacaciones");
        m.setMontoObjetivo(new BigDecimal(objetivo));
        m.setAhorrado(new BigDecimal(ahorrado));
        m.setFechaLimite(fechaLimite);
        return m;
    }

    @Test
    void aporteSugeridoRepartePorLosMesesQueFaltan() {
        LocalDate hoy = LocalDate.of(2026, 11, 15);
        BigDecimal sugerido = MetasService.aporteSugerido(new BigDecimal("500000"), LocalDate.of(2027, 4, 15), hoy);
        assertEquals(0, new BigDecimal("100000").compareTo(sugerido));
    }

    @Test
    void aporteSugeridoRedondeaHaciaArribaYUsaAlMenosUnMes() {
        LocalDate hoy = LocalDate.of(2026, 11, 15);
        BigDecimal enTresMeses = MetasService.aporteSugerido(new BigDecimal("100000"), LocalDate.of(2027, 2, 10), hoy);
        assertEquals(0, new BigDecimal("33334").compareTo(enTresMeses));
        BigDecimal esteMes = MetasService.aporteSugerido(new BigDecimal("80000"), LocalDate.of(2026, 11, 28), hoy);
        assertEquals(0, new BigDecimal("80000").compareTo(esteMes));
    }

    @Test
    void sinFechaLimiteNoHayAporteSugerido() {
        assertNull(MetasService.aporteSugerido(new BigDecimal("500000"), null, LocalDate.of(2026, 11, 15)));
    }

    @Test
    void calculaPorcentajeYLoQueFalta() {
        MetaDTO dto = MetasService.aDto(meta("1000000", "250000", null), LocalDate.of(2026, 11, 15));
        assertEquals(25, dto.porcentaje());
        assertEquals(0, new BigDecimal("750000").compareTo(dto.falta()));
        assertFalse(dto.cumplida());
    }

    @Test
    void unaMetaCompletaEstaCumplidaYNoSugiereAporte() {
        MetaDTO dto = MetasService.aDto(meta("300000", "300000", LocalDate.of(2027, 5, 1)), LocalDate.of(2026, 11, 15));
        assertEquals(100, dto.porcentaje());
        assertTrue(dto.cumplida());
        assertEquals(0, BigDecimal.ZERO.compareTo(dto.falta()));
        assertNull(dto.aporteMensualSugerido());
    }
}

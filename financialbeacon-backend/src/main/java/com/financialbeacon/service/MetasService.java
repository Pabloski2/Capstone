package com.financialbeacon.service;

import com.financialbeacon.dto.MetasDTOs.MetaDTO;
import com.financialbeacon.dto.MetasDTOs.MetaRequest;
import com.financialbeacon.dto.MetasDTOs.MetasResumenDTO;
import com.financialbeacon.dto.ResumenMensualDTO;
import com.financialbeacon.exception.ApiException;
import com.financialbeacon.model.AporteMeta;
import com.financialbeacon.model.MetaAhorro;
import com.financialbeacon.model.User;
import com.financialbeacon.repository.AporteMetaRepository;
import com.financialbeacon.repository.MetaAhorroRepository;
import com.financialbeacon.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/**
 * Metas de ahorro. Lo que aportas a una meta se descuenta de lo que te queda libre ese mes
 * (ahorro estimado menos aportes); un retiro saca el dinero de la meta sin volver al mes.
 */
@Service
public class MetasService {

    static final int MAX_METAS = 20;

    private final MetaAhorroRepository metaRepository;
    private final AporteMetaRepository aporteRepository;
    private final UserRepository userRepository;
    private final FinanzasService finanzasService;

    public MetasService(MetaAhorroRepository metaRepository, AporteMetaRepository aporteRepository,
                        UserRepository userRepository, FinanzasService finanzasService) {
        this.metaRepository = metaRepository;
        this.aporteRepository = aporteRepository;
        this.userRepository = userRepository;
        this.finanzasService = finanzasService;
    }

    @Transactional(readOnly = true)
    public MetasResumenDTO resumen(Long userId, Integer mes, Integer anio) {
        LocalDate hoy = LocalDate.now();
        int m = mes == null ? hoy.getMonthValue() : mes;
        int a = anio == null ? hoy.getYear() : anio;
        ResumenMensualDTO resumen = finanzasService.obtenerResumenMensual(userId, m, a);
        List<MetaDTO> metas = metaRepository.findByUserIdOrderByIdDesc(userId).stream()
                .map(meta -> aDto(meta, hoy)).toList();
        BigDecimal totalAhorrado = metas.stream().map(MetaDTO::ahorrado).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new MetasResumenDTO(metas, resumen.getAhorroEstimado(), resumen.getAportesMetas(),
                resumen.getLibreTrasMetas(), totalAhorrado);
    }

    @Transactional
    public MetaDTO crear(Long userId, MetaRequest req) {
        User user = buscarUsuario(userId);
        if (metaRepository.countByUserId(userId) >= MAX_METAS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Puedes tener hasta " + MAX_METAS + " metas. Elimina una para crear otra.");
        }
        LocalDate hoy = LocalDate.now();
        if (req.fechaLimite() != null && !req.fechaLimite().isAfter(hoy)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha límite debe ser posterior a hoy");
        }
        MetaAhorro meta = new MetaAhorro();
        meta.setNombre(req.nombre().trim());
        meta.setIcono(req.icono() == null || req.icono().isBlank() ? null : req.icono().trim());
        meta.setMontoObjetivo(req.montoObjetivo());
        meta.setAhorrado(BigDecimal.ZERO);
        meta.setFechaLimite(req.fechaLimite());
        meta.setCreadaEn(hoy);
        meta.setUser(user);
        return aDto(metaRepository.save(meta), hoy);
    }

    /** Elimina la meta y sus movimientos: el dinero aportado vuelve a quedar libre en el mes. */
    @Transactional
    public void eliminar(Long userId, Long metaId) {
        MetaAhorro meta = buscarMeta(userId, metaId);
        aporteRepository.deleteByMetaId(meta.getId());
        metaRepository.delete(meta);
    }

    @Transactional
    public MetaDTO aportar(Long userId, Long metaId, BigDecimal monto, LocalDate fecha) {
        User user = buscarUsuario(userId);
        MetaAhorro meta = buscarMeta(userId, metaId);
        LocalDate dia = fecha == null ? LocalDate.now() : fecha;
        if (dia.getYear() < 2000 || dia.getYear() > 2100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha no es válida");
        }
        BigDecimal falta = meta.getMontoObjetivo().subtract(meta.getAhorrado());
        if (falta.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Esta meta ya está cumplida");
        }
        if (monto.compareTo(falta) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A esta meta solo le faltan $" + clp(falta) + " para cumplirse");
        }
        ResumenMensualDTO resumen = finanzasService.obtenerResumenMensual(userId, dia.getMonthValue(), dia.getYear());
        BigDecimal libre = resumen.getLibreTrasMetas();
        if (monto.compareTo(libre) > 0) {
            String detalle = libre.signum() > 0
                    ? "Este mes solo te quedan $" + clp(libre) + " libres para destinar a metas"
                    : "Este mes no te queda dinero libre para destinar a metas. Registra tu ingreso y tus gastos del mes";
            throw new ApiException(HttpStatus.BAD_REQUEST, detalle);
        }
        aporteRepository.save(new AporteMeta(monto, dia, meta, user));
        meta.setAhorrado(meta.getAhorrado().add(monto));
        return aDto(metaRepository.save(meta), LocalDate.now());
    }

    @Transactional
    public MetaDTO retirar(Long userId, Long metaId, BigDecimal monto) {
        User user = buscarUsuario(userId);
        MetaAhorro meta = buscarMeta(userId, metaId);
        if (monto.compareTo(meta.getAhorrado()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes retirar más de lo ahorrado ($" + clp(meta.getAhorrado()) + ")");
        }
        aporteRepository.save(new AporteMeta(monto.negate(), LocalDate.now(), meta, user));
        meta.setAhorrado(meta.getAhorrado().subtract(monto));
        return aDto(metaRepository.save(meta), LocalDate.now());
    }

    // ---- auxiliares ----

    static MetaDTO aDto(MetaAhorro meta, LocalDate hoy) {
        BigDecimal objetivo = meta.getMontoObjetivo();
        BigDecimal ahorrado = meta.getAhorrado();
        BigDecimal falta = objetivo.subtract(ahorrado).max(BigDecimal.ZERO);
        int porcentaje = objetivo.signum() <= 0 ? 0
                : Math.min(100, ahorrado.multiply(BigDecimal.valueOf(100)).divide(objetivo, 0, RoundingMode.FLOOR).intValue());
        boolean cumplida = falta.signum() == 0;
        return new MetaDTO(meta.getId(), meta.getNombre(), meta.getIcono(), objetivo, ahorrado, falta, porcentaje,
                meta.getFechaLimite(), cumplida, cumplida ? null : aporteSugerido(falta, meta.getFechaLimite(), hoy));
    }

    /** Cuánto aportar cada mes para llegar a la fecha límite (null si la meta no tiene fecha). */
    static BigDecimal aporteSugerido(BigDecimal falta, LocalDate fechaLimite, LocalDate hoy) {
        if (fechaLimite == null) return null;
        long meses = ChronoUnit.MONTHS.between(YearMonth.from(hoy), YearMonth.from(fechaLimite));
        if (meses < 1) meses = 1;
        return falta.divide(BigDecimal.valueOf(meses), 0, RoundingMode.CEILING);
    }

    private static String clp(BigDecimal valor) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(valor.setScale(0, RoundingMode.HALF_UP));
    }

    private User buscarUsuario(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Tu sesión no es válida. Inicia sesión nuevamente."));
    }

    private MetaAhorro buscarMeta(Long userId, Long metaId) {
        return metaRepository.findByIdAndUserId(metaId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No encontramos esa meta"));
    }
}

package com.financialbeacon.controller;

import com.financialbeacon.dto.MetasDTOs.MetaDTO;
import com.financialbeacon.dto.MetasDTOs.MetaRequest;
import com.financialbeacon.dto.MetasDTOs.MetasResumenDTO;
import com.financialbeacon.dto.MetasDTOs.MontoRequest;
import com.financialbeacon.security.AuthInterceptor;
import com.financialbeacon.service.MetasService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** El id del usuario sale siempre del token (atributo "userId"), nunca de la petición. */
@RestController
@RequestMapping("/api/metas")
public class MetaController {

    private final MetasService metasService;

    public MetaController(MetasService metasService) {
        this.metasService = metasService;
    }

    @GetMapping
    public ResponseEntity<MetasResumenDTO> listar(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) Integer anio) {
        return ResponseEntity.ok(metasService.resumen(userId, mes, anio));
    }

    @PostMapping
    public ResponseEntity<MetaDTO> crear(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @Valid @RequestBody MetaRequest req) {
        return ResponseEntity.ok(metasService.crear(userId, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @PathVariable Long id) {
        metasService.eliminar(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/aportes")
    public ResponseEntity<MetaDTO> aportar(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @PathVariable Long id,
            @Valid @RequestBody MontoRequest req) {
        return ResponseEntity.ok(metasService.aportar(userId, id, req.monto(), req.fecha()));
    }

    @PostMapping("/{id}/retiros")
    public ResponseEntity<MetaDTO> retirar(
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID) Long userId,
            @PathVariable Long id,
            @Valid @RequestBody MontoRequest req) {
        return ResponseEntity.ok(metasService.retirar(userId, id, req.monto()));
    }
}

package com.financialbeacon.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Meta de ahorro de un usuario: para qué ahorra, cuánto quiere juntar y cuánto lleva. */
@Entity
@Table(name = "metas_ahorro")
public class MetaAhorro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(length = 16)
    private String icono;

    @Column(nullable = false)
    private BigDecimal montoObjetivo;

    /** Dinero acumulado en la meta (aportes menos retiros). */
    @Column(nullable = false)
    private BigDecimal ahorrado = BigDecimal.ZERO;

    private LocalDate fechaLimite;

    @Column(nullable = false)
    private LocalDate creadaEn = LocalDate.now();

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public MetaAhorro() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }
    public BigDecimal getMontoObjetivo() { return montoObjetivo; }
    public void setMontoObjetivo(BigDecimal montoObjetivo) { this.montoObjetivo = montoObjetivo; }
    public BigDecimal getAhorrado() { return ahorrado; }
    public void setAhorrado(BigDecimal ahorrado) { this.ahorrado = ahorrado; }
    public LocalDate getFechaLimite() { return fechaLimite; }
    public void setFechaLimite(LocalDate fechaLimite) { this.fechaLimite = fechaLimite; }
    public LocalDate getCreadaEn() { return creadaEn; }
    public void setCreadaEn(LocalDate creadaEn) { this.creadaEn = creadaEn; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}

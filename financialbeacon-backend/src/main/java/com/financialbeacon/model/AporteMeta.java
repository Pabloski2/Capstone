package com.financialbeacon.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Movimiento de una meta de ahorro. Un monto positivo es un aporte (se descuenta de lo que te queda
 * libre ese mes); un monto negativo es un retiro (el dinero sale de la meta y no vuelve al mes).
 */
@Entity
@Table(name = "aportes_meta")
public class AporteMeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private BigDecimal monto;

    @Column(nullable = false)
    private LocalDate fecha;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "meta_id", nullable = false)
    private MetaAhorro meta;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public AporteMeta() {}

    public AporteMeta(BigDecimal monto, LocalDate fecha, MetaAhorro meta, User user) {
        this.monto = monto;
        this.fecha = fecha;
        this.meta = meta;
        this.user = user;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public MetaAhorro getMeta() { return meta; }
    public void setMeta(MetaAhorro meta) { this.meta = meta; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
}

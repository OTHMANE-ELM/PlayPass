package com.emsi.playpass.entity;

import com.emsi.playpass.enums.ModePaiement;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name="reglements")
public class Reglement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="partie_id", unique=true, nullable=false)
    private Partie partie;
    @Column(nullable=false, precision=20, scale=2)
    private BigDecimal montant;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=20)
    private ModePaiement modePaiement;
    @Column(nullable=false)
    private LocalDateTime datePaiement;
    @Column(nullable=false, unique=true, length=40)
    private String reference;

    protected Reglement() {}

    public Reglement(Partie partie, ModePaiement mode, LocalDateTime instant) {
        this.partie = partie;
        montant = partie.getMontant();
        modePaiement = mode;
        datePaiement = instant;
        reference = "PP-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(java.util.Locale.ROOT);
    }

    public Long getId() { return id; }
    public Partie getPartie() { return partie; }
    public BigDecimal getMontant() { return montant; }
    public ModePaiement getModePaiement() { return modePaiement; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public String getReference() { return reference; }
}

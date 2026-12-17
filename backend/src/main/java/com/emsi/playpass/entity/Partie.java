package com.emsi.playpass.entity;

import com.emsi.playpass.enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name="parties")
public class Partie {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="poste_id", nullable=false)
    private Poste poste;
    @OneToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="reservation_id", unique=true)
    private Reservation reservation;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=16)
    private TypeActivite activite;
    @Column(nullable=false)
    private LocalDateTime debutReel;
    @Column(nullable=false)
    private LocalDateTime finPrevue;
    private LocalDateTime finReelle;
    @Column(nullable=false)
    private int nombreJoueurs;
    @Column(nullable=false, precision=10, scale=2)
    private BigDecimal tarifHoraire;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=16)
    private StatutPartie statut;

    protected Partie() {}

    public Partie(Poste poste, Reservation reservation, LocalDateTime debut, LocalDateTime fin, int joueurs) {
        this.poste = poste;
        this.reservation = reservation;
        debutReel = debut;
        finPrevue = fin;
        nombreJoueurs = joueurs;
        tarifHoraire = poste.getTarifHoraire();
        activite = poste.getType();
        statut = StatutPartie.EN_COURS;
    }

    public void prolonger(Poste destination, LocalDateTime nouvelleFin) {
        poste = destination;
        finPrevue = nouvelleFin;
    }

    @Column(precision=20, scale=2)
    private BigDecimal montant;

    public BigDecimal getMontant() { return montant; }

    public void cloturer(LocalDateTime instant, BigDecimal montant) {
        if (statut == StatutPartie.EN_COURS) {
            finReelle = instant;
            this.montant = montant;
            statut = StatutPartie.TERMINEE;
        }
    }

    public Long getId() { return id; }
    public Poste getPoste() { return poste; }
    public Reservation getReservation() { return reservation; }
    public TypeActivite getActivite() { return activite; }
    public LocalDateTime getDebutReel() { return debutReel; }
    public LocalDateTime getFinPrevue() { return finPrevue; }
    public LocalDateTime getFinReelle() { return finReelle; }
    public int getNombreJoueurs() { return nombreJoueurs; }
    public BigDecimal getTarifHoraire() { return tarifHoraire; }
    public StatutPartie getStatut() { return statut; }
}

package com.emsi.playpass.entity;

import com.emsi.playpass.enums.StatutReservation;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name="reservations")
public class Reservation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Version
    private Long version;
    @Column(nullable=false, length=120)
    private String nomClient;
    @Column(length=24)
    private String telephoneClient;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="poste_id", nullable=false)
    private Poste poste;
    @Column(nullable=false)
    private LocalDateTime dateHeureDebut;
    @Column(nullable=false)
    private LocalDateTime dateHeureFin;
    @Column(nullable=false)
    private Integer nombreJoueurs;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=16)
    private StatutReservation statut;
    @Column(length=1000)
    private String commentaire;
    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;
    private LocalDateTime dateAnnulation;

    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public String getNomClient() { return nomClient; }
    public void setNomClient(String valeur) { nomClient = valeur; }
    public String getTelephoneClient() { return telephoneClient; }
    public void setTelephoneClient(String valeur) { telephoneClient = valeur; }
    public Poste getPoste() { return poste; }
    public void setPoste(Poste valeur) { poste = valeur; }
    public LocalDateTime getDateHeureDebut() { return dateHeureDebut; }
    public void setDateHeureDebut(LocalDateTime valeur) { dateHeureDebut = valeur; }
    public LocalDateTime getDateHeureFin() { return dateHeureFin; }
    public void setDateHeureFin(LocalDateTime valeur) { dateHeureFin = valeur; }
    public Integer getNombreJoueurs() { return nombreJoueurs; }
    public void setNombreJoueurs(Integer valeur) { nombreJoueurs = valeur; }
    public StatutReservation getStatut() { return statut; }
    public void setStatut(StatutReservation valeur) { statut = valeur; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String valeur) { commentaire = valeur; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime valeur) { dateCreation = valeur; }
    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime valeur) { dateModification = valeur; }
    public LocalDateTime getDateAnnulation() { return dateAnnulation; }
    public void setDateAnnulation(LocalDateTime valeur) { dateAnnulation = valeur; }
}

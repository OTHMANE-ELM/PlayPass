package com.emsi.playpass.entity;

import com.emsi.playpass.enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "postes")
public class Poste {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, unique=true, length=100)
    private String nom;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=16)
    private TypeActivite type;
    @Column(nullable=false, precision=10, scale=2)
    private BigDecimal tarifHoraire;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=16)
    private EtatTechnique etatTechnique = EtatTechnique.EN_SERVICE;
    private Integer nombreManettes;
    @Column(length=1000)
    private String description;
    @CreationTimestamp
    private LocalDateTime dateCreation;
    @UpdateTimestamp
    private LocalDateTime dateModification;

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public TypeActivite getType() { return type; }
    public void setType(TypeActivite type) { this.type = type; }
    public BigDecimal getTarifHoraire() { return tarifHoraire; }
    public void setTarifHoraire(BigDecimal tarifHoraire) { this.tarifHoraire = tarifHoraire; }
    public EtatTechnique getEtatTechnique() { return etatTechnique; }
    public void setEtatTechnique(EtatTechnique etatTechnique) { this.etatTechnique = etatTechnique; }
    public Integer getNombreManettes() { return nombreManettes; }
    public void setNombreManettes(Integer nombreManettes) { this.nombreManettes = nombreManettes; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateModification() { return dateModification; }
}

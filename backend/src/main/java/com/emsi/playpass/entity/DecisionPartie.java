package com.emsi.playpass.entity;

import com.emsi.playpass.enums.TypeDecision;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import static com.emsi.playpass.enums.TypeDecision.*;

@Entity
@Table(name="decisions_partie")
public class DecisionPartie {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Partie partie;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Poste source;
    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    private Poste destination;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable=false, length=32)
    private TypeDecision type;
    private LocalDateTime decideLe;
    private LocalDateTime finInitiale;
    private Integer minutesDemandees;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private LocalDateTime traiteLe;

    protected DecisionPartie() {}

    public DecisionPartie(Partie partie, TypeDecision type, LocalDateTime instant) {
        this.partie = partie;
        this.type = type;
        source = destination = partie.getPoste();
        finInitiale = partie.getFinPrevue();
        decideLe = instant;
    }

    public void planifier(Poste poste, int demande, LocalDateTime debut, LocalDateTime fin) {
        destination = poste;
        minutesDemandees = demande;
        this.debut = debut;
        this.fin = fin;
        if (!source.getId().equals(poste.getId())) type = TRANSFERT_PREVU;
    }

    public boolean enAttente(LocalDateTime instant) {
        return type == TRANSFERT_PREVU && fin.isAfter(instant);
    }

    public void traiter(boolean executer, LocalDateTime instant) {
        type = executer ? TRANSFERT_EFFECTUE : TRANSFERT_ANNULE;
        traiteLe = instant;
    }

    public String revision() { return id + "-" + type; }
    public Long getId() { return id; }
    public Partie getPartie() { return partie; }
    public Poste getSource() { return source; }
    public Poste getDestination() { return destination; }
    public TypeDecision getType() { return type; }
    public LocalDateTime getDecideLe() { return decideLe; }
    public LocalDateTime getFinInitiale() { return finInitiale; }
    public Integer getMinutesDemandees() { return minutesDemandees; }
    public LocalDateTime getDebut() { return debut; }
    public LocalDateTime getFin() { return fin; }
    public LocalDateTime getTraiteLe() { return traiteLe; }
}

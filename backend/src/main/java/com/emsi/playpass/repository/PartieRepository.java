package com.emsi.playpass.repository;

import com.emsi.playpass.entity.Partie;
import com.emsi.playpass.enums.StatutPartie;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface PartieRepository extends JpaRepository<Partie,Long> {
    @Query("""
        select p from Partie p join fetch p.poste left join fetch p.reservation
        where (:statut is null or p.statut=:statut) order by p.debutReel desc, p.id desc
        """)
    List<Partie> lister(StatutPartie statut);

    @Query("""
        select p from Partie p join fetch p.poste left join fetch p.reservation
        where p.debutReel < :fin and (p.finReelle > :debut or
            p.statut=EN_COURS)
        """)
    List<Partie> duJour(LocalDateTime debut, LocalDateTime fin);

    @Query("select p.poste.id from Partie p where p.id=:id")
    Optional<Long> posteDe(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Partie p where p.id=:id")
    Optional<Partie> verrouiller(long id);

    @Query("select p.poste.id from Partie p where p.statut=EN_COURS")
    Set<Long> occupes();

    // Le début demandé est nécessairement futur. Après échéance, la libération reste inconnue.
    @Query("""
        select p.poste.id from Partie p where p.statut=EN_COURS
        and (p.finPrevue<=:instant or p.finPrevue>:debut)
        and (:poste is null or p.poste.id=:poste)
        """)
    Set<Long> indisponibles(LocalDateTime instant, LocalDateTime debut, Long poste);

    @Query("select p.nombreJoueurs from Partie p where p.poste.id=:poste and p.statut=EN_COURS")
    Optional<Integer> joueursActifs(long poste);

    @Query("select p.reservation.id from Partie p where p.reservation.id in :ids")
    Set<Long> reservationsUtilisees(Collection<Long> ids);

    boolean existsByReservationId(long id);
    boolean existsByPosteId(long id);
}

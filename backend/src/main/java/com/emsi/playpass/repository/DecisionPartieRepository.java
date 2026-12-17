package com.emsi.playpass.repository;

import com.emsi.playpass.entity.DecisionPartie;
import org.springframework.data.jpa.repository.*;
import java.time.LocalDateTime;
import java.util.*;

public interface DecisionPartieRepository extends JpaRepository<DecisionPartie, Long> {
    @Query("""
        select d from DecisionPartie d join fetch d.partie p left join fetch p.reservation
        join fetch d.source join fetch d.destination
        where (d.type=TRANSFERT_PREVU and d.debut < :fin and d.fin > :debut)
           or (d.type=TRANSFERT_EFFECTUE and p.debutReel < :fin
               and (p.finReelle is null or p.finReelle > :debut))
        order by d.traiteLe, d.id
        """)
    List<DecisionPartie> transferts(LocalDateTime debut, LocalDateTime fin);

    Optional<DecisionPartie> findFirstByPartieIdOrderByIdDesc(long partieId);
    @EntityGraph(attributePaths={"source","destination"})
    List<DecisionPartie> findByPartieIdOrderByIdDesc(long partieId);

    @Query("""
        select d from DecisionPartie d join fetch d.source join fetch d.destination
        where d.id in (select max(j.id) from DecisionPartie j where j.partie.id in :ids group by j.partie.id)
        """)
    List<DecisionPartie> dernieres(Collection<Long> ids);

    @Query("select d.destination.id from DecisionPartie d where d.id=:id and d.partie.id=:partie")
    Optional<Long> destination(long partie, long id);

    @Query("""
        select d.destination.id from DecisionPartie d
        where d.partie.id=:partie and d.type=TRANSFERT_PREVU and d.fin>:instant
        """)
    Optional<Long> destinationPrevue(long partie, LocalDateTime instant);

    @Query("""
        select distinct d.destination.id from DecisionPartie d where d.type=TRANSFERT_PREVU
        and d.debut<:fin and d.fin>:debut and (:exclure is null or d.id<>:exclure)
        """)
    Set<Long> conflits(LocalDateTime debut, LocalDateTime fin, Long exclure);

    @Query("""
        select min(d.debut) from DecisionPartie d where d.destination.id=:poste
        and d.type=TRANSFERT_PREVU and d.fin>:debut
        """)
    LocalDateTime prochain(long poste, LocalDateTime debut);

    @Query("""
        select max(d.partie.nombreJoueurs) from DecisionPartie d
        where d.destination.id=:poste and d.type=TRANSFERT_PREVU and d.fin>:instant
        """)
    Integer joueursMax(long poste, LocalDateTime instant);

    boolean existsBySourceIdOrDestinationId(long source, long destination);

    @Query("""
        select new com.emsi.playpass.repository.Blocage(d.destination.id, d.debut, d.fin)
        from DecisionPartie d where d.type=TRANSFERT_PREVU and d.debut<:fin and d.fin>:debut
        """)
    List<Blocage> blocages(LocalDateTime debut, LocalDateTime fin);
}

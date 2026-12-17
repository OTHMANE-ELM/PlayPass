package com.emsi.playpass.repository;

import com.emsi.playpass.entity.Reservation;
import com.emsi.playpass.enums.*;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Pageable;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id=:id")
    Optional<Reservation> verrouiller(long id);

    @Query("""
        select min(r.dateHeureDebut) from Reservation r where r.poste.id=:poste
        and r.statut=CONFIRMEE and r.dateHeureFin>:debut
        """)
    LocalDateTime prochaine(long poste, LocalDateTime debut);

    boolean existsByPosteId(long posteId);

    @Query("""
        select max(r.nombreJoueurs) from Reservation r
        where r.poste.id=:id and r.statut=CONFIRMEE and r.dateHeureFin>:instant
        """)
    Integer joueursMax(long id, LocalDateTime instant);

    @Query("""
        select distinct r.poste.id from Reservation r
        where r.statut=CONFIRMEE and r.dateHeureDebut<:fin and r.dateHeureFin>:debut
        and (:exclure is null or r.id<>:exclure) and (:poste is null or r.poste.id=:poste)
        """)
    Set<Long> conflits(LocalDateTime debut, LocalDateTime fin, Long exclure, Long poste);

    @Query("""
        select r from Reservation r join fetch r.poste p
        where (:debut is null or r.dateHeureFin>:debut)
          and (:fin is null or r.dateHeureDebut<:fin)
          and (:apres is null or r.dateHeureDebut>:apres)
          and (:type is null or p.type=:type) and (:poste is null or p.id=:poste)
          and (:statut is null or r.statut=:statut)
          and locate(lower(:nom),lower(r.nomClient))>0
          and (:tel='' or locate(:tel,r.telephoneClient)>0)
        order by r.dateHeureDebut,r.id
        """)
    List<Reservation> chercher(LocalDateTime debut, LocalDateTime fin, LocalDateTime apres,
        TypeActivite type, Long poste, StatutReservation statut, String nom, String tel, Pageable page);

    @Query("""
        select r.statut from Reservation r
        where r.dateHeureFin>:debut and r.dateHeureDebut<:fin
        """)
    List<StatutReservation> statuts(LocalDateTime debut, LocalDateTime fin);

    @Query("""
        select new com.emsi.playpass.repository.Blocage(r.poste.id, r.dateHeureDebut, r.dateHeureFin)
        from Reservation r where r.statut=CONFIRMEE and r.dateHeureDebut<:fin and r.dateHeureFin>:debut
        """)
    List<Blocage> blocages(LocalDateTime debut, LocalDateTime fin);
}

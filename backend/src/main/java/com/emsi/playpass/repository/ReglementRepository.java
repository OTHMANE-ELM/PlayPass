package com.emsi.playpass.repository;

import com.emsi.playpass.entity.*;
import com.emsi.playpass.enums.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ReglementRepository extends JpaRepository<Reglement,Long> {
    Optional<Reglement> findByPartieId(long id);
    boolean existsByPartieId(long id);

    @Query("select r.partie.id from Reglement r where r.partie.id in :ids")
    Set<Long> payees(Collection<Long> ids);

    @Query("""
        select p from Partie p join fetch p.poste left join fetch p.reservation
        where p.statut=TERMINEE and not exists (select 1 from Reglement r where r.partie=p)
        order by p.finReelle desc, p.id desc
        """)
    List<Partie> impayees();

    @Query("""
        select r from Reglement r join fetch r.partie p join fetch p.poste left join fetch p.reservation c
        where (:debut is null or r.datePaiement>=:debut) and (:fin is null or r.datePaiement<:fin)
        and (:activite is null or p.activite=:activite) and (:poste is null or p.poste.id=:poste)
        and (:mode is null or r.modePaiement=:mode)
        and (:client='' or locate(lower(:client),lower(c.nomClient))>0)
        and locate(lower(:reference),lower(r.reference))>0
        order by r.datePaiement desc, r.id desc
        """)
    List<Reglement> chercher(LocalDateTime debut, LocalDateTime fin, TypeActivite activite,
        Long poste, ModePaiement mode, String client, String reference);
}

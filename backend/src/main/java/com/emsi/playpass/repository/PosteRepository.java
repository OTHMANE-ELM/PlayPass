package com.emsi.playpass.repository;

import com.emsi.playpass.entity.Poste;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;

public interface PosteRepository extends JpaRepository<Poste, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Poste p where p.id=:id")
    Optional<Poste> verrouiller(long id);

    Optional<Poste> findByNomIgnoreCase(String nom);
    List<Poste> findByNomContainingIgnoreCaseOrderById(String recherche);
}

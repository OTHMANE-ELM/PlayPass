package com.emsi.playpass.mapper;

import com.emsi.playpass.dto.*;
import com.emsi.playpass.entity.Poste;
import com.emsi.playpass.enums.*;

public class PosteMapper {
    public static void appliquer(Poste p, PosteRequest r) {
        p.setNom(r.nom());
        p.setType(r.type());
        p.setTarifHoraire(r.tarifHoraire());
        if (r.etatTechnique() != null) p.setEtatTechnique(r.etatTechnique());
        p.setNombreManettes(r.type() == TypeActivite.PS5 ? r.nombreManettes() : null);
        p.setDescription(r.description());
    }

    public static PosteResponse reponse(Poste p, Statut statut) {
        return new PosteResponse(p.getId(), p.getNom(), p.getType(), p.getTarifHoraire(),
            p.getEtatTechnique(), p.getNombreManettes(), p.getDescription(),
            p.getDateCreation(), p.getDateModification(), statut);
    }
}

package com.emsi.playpass.service;

import com.emsi.playpass.dto.Recettes;
import com.emsi.playpass.enums.TypeActivite;
import com.emsi.playpass.exception.ErreurMetier;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class RecettesService {
    private final JdbcTemplate jdbc;
    private final Clock horloge;

    public RecettesService(JdbcTemplate jdbc, Clock horloge) {
        this.jdbc = jdbc;
        this.horloge = horloge;
    }

    public LocalDate jour(LocalDate date) {
        if (date == null) return LocalDate.now(horloge);
        if (date.getYear() < 1001 || date.getYear() > 9998)
            throw new ErreurMetier(HttpStatus.BAD_REQUEST, "date", "Date hors limites.");
        return date;
    }

    // Un seul instantané pour le total encaissé du jour et le solde global.
    public Recettes statistiques(LocalDate date) {
        var j = jour(date);
        return jdbc.queryForObject("""
            select * from (
              select count(*) payees, coalesce(sum(montant),0) total,
                coalesce(sum(case when mode_paiement='ESPECES' then montant else 0 end),0) especes,
                coalesce(sum(case when mode_paiement='CARTE_BANCAIRE' then montant else 0 end),0) carte
              from reglements where date_paiement>=? and date_paiement<?
            ) recettes cross join (
              select count(*) impayees, coalesce(sum(p.montant),0) reste, count(*)-count(p.montant) incompletes
              from parties p where p.statut='TERMINEE'
              and not exists (select 1 from reglements r where r.partie_id=p.id)
            ) solde
            """, (rs,n) -> new Recettes(j, rs.getBigDecimal("total"),rs.getBigDecimal("reste"),
                rs.getLong("payees"),rs.getLong("impayees"),rs.getLong("incompletes"),
                rs.getBigDecimal("especes"),rs.getBigDecimal("carte")),
            j.atStartOfDay(),j.plusDays(1).atStartOfDay());
    }

    public List<Recettes.Jour> evolution(LocalDate date) {
        var fin = jour(date);
        var debut = fin.minusDays(6);
        Map<LocalDate,BigDecimal> totaux = new HashMap<>();
        jdbc.query("""
            select cast(date_paiement as date), sum(montant) from reglements
            where date_paiement>=? and date_paiement<? group by cast(date_paiement as date)
            """, rs -> { totaux.put(rs.getDate(1).toLocalDate(), rs.getBigDecimal(2)); },
            debut.atStartOfDay(),fin.plusDays(1).atStartOfDay());
        return IntStream.range(0,7).mapToObj(debut::plusDays)
            .map(j -> new Recettes.Jour(j, totaux.getOrDefault(j, BigDecimal.ZERO))).toList();
    }

    public List<Recettes.Activite> parActivite(LocalDate date) {
        var j = jour(date);
        var totaux = new EnumMap<TypeActivite,BigDecimal>(TypeActivite.class);
        jdbc.query("""
            select p.activite, sum(r.montant) from reglements r join parties p on p.id=r.partie_id
            where r.date_paiement>=? and r.date_paiement<? group by p.activite
            """, rs -> { totaux.put(TypeActivite.valueOf(rs.getString(1)),rs.getBigDecimal(2)); },
            j.atStartOfDay(),j.plusDays(1).atStartOfDay());
        return Arrays.stream(TypeActivite.values())
            .map(a -> new Recettes.Activite(a,totaux.getOrDefault(a, BigDecimal.ZERO))).toList();
    }
}

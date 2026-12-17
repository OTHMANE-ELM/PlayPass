package com.emsi.playpass.service;

import com.emsi.playpass.dto.EncaissementResponse;
import com.emsi.playpass.enums.ModePaiement;
import com.emsi.playpass.exception.ErreurMetier;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ExportReglements {
    private static final Pattern FORMULE = Pattern.compile("^[\\p{Z}\\p{C}]*[=+@\\-＝＋＠－]");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private String champ(String texte) {
        String valeur = texte.replaceAll("[\\p{Cc}]+", " ");
        if (FORMULE.matcher(valeur).find()) valeur = "'" + valeur;
        return "\"" + valeur.replace("\"","\"\"") + "\"";
    }

    private String montant(BigDecimal n) { return n.toPlainString().replace('.', ','); }

    public byte[] generer(List<EncaissementResponse> lignes) {
        var sortie = new ByteArrayOutputStream();
        try (Writer w = new BufferedWriter(new OutputStreamWriter(sortie, StandardCharsets.UTF_8))) {
            w.write("\uFEFFRéférence;Date du règlement;Poste;Activité;Durée réelle (s);Tarif horaire (MAD);Montant encaissé (MAD);Mode de paiement\r\n");
            for (var r : lignes) {
                String activite = switch (r.activite()) {
                    case BILLARD -> "Billard";
                    case BABY_FOOT -> "Baby-foot";
                    case PS5 -> "PlayStation 5";
                };
                w.write(String.join(";", champ(r.reference()), DATE.format(r.datePaiement()), champ(r.nomPoste()),
                    champ(activite), r.dureeReelleSecondes().toString(), montant(r.tarifHoraire()), montant(r.montant()),
                    champ(r.modePaiement()==ModePaiement.ESPECES ? "Espèces" : "Carte bancaire")) + "\r\n");
            }
        } catch (IOException e) {
            throw new ErreurMetier(HttpStatus.INTERNAL_SERVER_ERROR,null,"Impossible de générer le fichier CSV.");
        }
        return sortie.toByteArray();
    }
}

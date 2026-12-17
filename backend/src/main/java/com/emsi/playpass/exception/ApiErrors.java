package com.emsi.playpass.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiErrors {
    record Erreur(int code, String message, Map<String,String> champs) {}

    private ResponseEntity<Erreur> erreur(int code, String message, String champ) {
        return ResponseEntity.status(code).body(new Erreur(code, message,
            champ == null ? Map.of() : Map.of(champ, message)));
    }

    @ExceptionHandler
    ResponseEntity<Erreur> metier(ErreurMetier e) {
        return erreur(e.code.value(), e.getMessage(), e.champ);
    }

    @ExceptionHandler
    ResponseEntity<Erreur> validation(MethodArgumentNotValidException e) {
        Map<String,String> champs = new LinkedHashMap<>();
        e.getFieldErrors().forEach(f -> champs.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(new Erreur(400, champs.values().iterator().next(), champs));
    }

    @ExceptionHandler
    ResponseEntity<Erreur> json(HttpMessageNotReadableException e) {
        String champ = e.getCause() instanceof JsonMappingException j && !j.getPath().isEmpty()
            ? j.getPath().getFirst().getFieldName() : null;
        return erreur(400, "nombreManettes".equals(champ) ? "Le nombre de manettes doit être entier."
            : "Données invalides. Vérifiez les champs et leur format.", champ);
    }

    @ExceptionHandler
    ResponseEntity<Erreur> parametre(MethodArgumentTypeMismatchException e) {
        return erreur(400, "Paramètre invalide.", e.getName());
    }

    @ExceptionHandler
    ResponseEntity<Erreur> conflit(DataIntegrityViolationException e) {
        return erreur(409, "Cette opération entre en conflit avec un enregistrement existant.", null);
    }

    @ExceptionHandler
    ResponseEntity<Erreur> absent(NoResourceFoundException e) {
        return erreur(404, "Ressource introuvable.", null);
    }

    @ExceptionHandler({org.springframework.dao.ConcurrencyFailureException.class,
        jakarta.persistence.LockTimeoutException.class, jakarta.persistence.PessimisticLockException.class})
    ResponseEntity<Erreur> concurrence(Exception e) {
        return erreur(409, "Une autre opération a modifié les données. Actualisez puis réessayez.", null);
    }

    @ExceptionHandler
    ResponseEntity<Erreur> manquant(org.springframework.web.bind.MissingServletRequestParameterException e) {
        return erreur(400, "Un paramètre obligatoire est absent.", e.getParameterName());
    }

    @ExceptionHandler
    ResponseEntity<Erreur> interne(Exception e) {
        LoggerFactory.getLogger(ApiErrors.class).error("Erreur interne", e);
        return erreur(500, "Le serveur ne peut pas traiter la demande actuellement.", null);
    }
}

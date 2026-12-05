package com.salamti.service;

import com.salamti.dto.CreneauResponse;
import com.salamti.dto.CreneauSaisiRequest;
import com.salamti.exception.ApiException;
import com.salamti.model.Disponibilite;
import com.salamti.model.Medecin;
import com.salamti.repository.DisponibiliteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** BF12 : le médecin saisit lui-même ses créneaux (date, heure de début, heure de fin). */
@Service
@RequiredArgsConstructor
public class CalendrierService {

    private static final int JOURS_MAX = 60;
    private static final int DUREE_MIN = 5;

    private final ComptesCourants courants;
    private final DisponibiliteRepository disponibilites;
    private final CreneauService creneaux;

    /** Créneaux du médecin pour un jour : libres ou réservés (avec le nom du patient). */
    @Transactional(readOnly = true)
    public List<CreneauResponse> creneaux(String email, LocalDate date) {
        Medecin m = courants.medecin(email);
        LocalDate jour = date == null ? CreneauService.aujourdhui() : date;
        return versReponses(m, jour);
    }

    /** Ajoute un créneau saisi par le médecin. */
    @Transactional
    public List<CreneauResponse> ajouter(String email, CreneauSaisiRequest r) {
        Medecin m = courants.medecin(email);
        LocalDate aujourdhui = CreneauService.aujourdhui();
        if (r.date().isBefore(aujourdhui)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date est déjà passée");
        }
        if (r.date().isAfter(aujourdhui.plusDays(JOURS_MAX))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Les créneaux sont ouverts sur " + JOURS_MAX + " jours au maximum");
        }
        if (!r.heureDebut().isBefore(r.heureFin())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "L'heure de fin doit être après l'heure de début");
        }
        if (r.heureDebut().plusMinutes(DUREE_MIN).isAfter(r.heureFin())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Un créneau doit durer au moins " + DUREE_MIN + " minutes");
        }
        for (Disponibilite d : disponibilites.findByMedecinIdAndDateDispoAndActifTrueOrderByHeureDebutAsc(m.getId(), r.date())) {
            if (r.heureDebut().isBefore(d.getHeureFin()) && r.heureFin().isAfter(d.getHeureDebut())) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Ce créneau chevauche " + d.getHeureDebut() + " - " + d.getHeureFin());
            }
        }
        Disponibilite d = new Disponibilite();
        d.setMedecin(m);
        d.setDateDispo(r.date());
        d.setHeureDebut(r.heureDebut());
        d.setHeureFin(r.heureFin());
        disponibilites.save(d);
        disponibilites.flush();
        return versReponses(m, r.date());
    }

    /** Supprime un créneau libre du médecin. Un créneau déjà réservé ne peut pas être supprimé. */
    @Transactional
    public List<CreneauResponse> supprimer(String email, Long id) {
        Medecin m = courants.medecin(email);
        Disponibilite d = disponibilites.findById(id)
                .filter(x -> x.getMedecin().getId().equals(m.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Créneau introuvable"));
        boolean reserve = creneaux.calculer(m, d.getDateDispo(), false).stream()
                .anyMatch(c -> c.id().equals(d.getId()) && !c.libre());
        if (reserve) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce créneau est déjà réservé par un patient");
        }
        LocalDate jour = d.getDateDispo();
        disponibilites.delete(d);
        disponibilites.flush();
        return versReponses(m, jour);
    }

    private List<CreneauResponse> versReponses(Medecin m, LocalDate jour) {
        return creneaux.calculer(m, jour, false).stream()
                .map(c -> new CreneauResponse(c.debut(), c.fin(), c.libre(),
                        c.occupant() == null ? null : CreneauService.nomComplet(c.occupant().getPatient()), c.id()))
                .toList();
    }
}

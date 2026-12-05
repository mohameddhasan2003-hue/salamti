package com.salamti.service;

import com.salamti.dto.ReferentielResponse;
import com.salamti.exception.ApiException;
import com.salamti.model.Service;
import com.salamti.model.Specialite;
import com.salamti.repository.MedecinRepository;
import com.salamti.repository.ServiceRepository;
import com.salamti.repository.SpecialiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** BF7 : gestion des services et des spécialités, avec le nombre de médecins rattachés. */
@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class ReferentielAdminService {

    private final ServiceRepository services;
    private final SpecialiteRepository specialites;
    private final MedecinRepository medecins;

    // ----- Services
    @Transactional(readOnly = true)
    public List<ReferentielResponse> listerServices() {
        return services.findAll().stream()
                .sorted(Comparator.comparing(Service::getNom, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new ReferentielResponse(s.getId(), s.getNom(), medecins.countByServiceId(s.getId())))
                .toList();
    }

    @Transactional
    public ReferentielResponse creerService(String nom) {
        String n = nom.trim();
        if (services.findByNomIgnoreCase(n).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce service existe déjà");
        }
        Service s = new Service();
        s.setNom(n);
        s = services.save(s);
        return new ReferentielResponse(s.getId(), s.getNom(), 0);
    }

    @Transactional
    public ReferentielResponse modifierService(Long id, String nom) {
        Service s = services.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Service introuvable"));
        String n = nom.trim();
        services.findByNomIgnoreCase(n).filter(autre -> !autre.getId().equals(id)).ifPresent(autre -> {
            throw new ApiException(HttpStatus.CONFLICT, "Ce service existe déjà");
        });
        s.setNom(n);
        return new ReferentielResponse(s.getId(), s.getNom(), medecins.countByServiceId(id));
    }

    @Transactional
    public void supprimerService(Long id) {
        Service s = services.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Service introuvable"));
        if (medecins.countByServiceId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce service contient des médecins : suppression impossible");
        }
        services.delete(s);
    }

    // ----- Spécialités
    @Transactional(readOnly = true)
    public List<ReferentielResponse> listerSpecialites() {
        return specialites.findAll().stream()
                .sorted(Comparator.comparing(Specialite::getNom, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new ReferentielResponse(s.getId(), s.getNom(), medecins.countBySpecialiteId(s.getId())))
                .toList();
    }

    @Transactional
    public ReferentielResponse creerSpecialite(String nom) {
        String n = nom.trim();
        if (specialites.findByNomIgnoreCase(n).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette spécialité existe déjà");
        }
        Specialite s = new Specialite();
        s.setNom(n);
        s = specialites.save(s);
        return new ReferentielResponse(s.getId(), s.getNom(), 0);
    }

    @Transactional
    public ReferentielResponse modifierSpecialite(Long id, String nom) {
        Specialite s = specialites.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Spécialité introuvable"));
        String n = nom.trim();
        specialites.findByNomIgnoreCase(n).filter(autre -> !autre.getId().equals(id)).ifPresent(autre -> {
            throw new ApiException(HttpStatus.CONFLICT, "Cette spécialité existe déjà");
        });
        s.setNom(n);
        return new ReferentielResponse(s.getId(), s.getNom(), medecins.countBySpecialiteId(id));
    }

    @Transactional
    public void supprimerSpecialite(Long id) {
        Specialite s = specialites.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Spécialité introuvable"));
        if (medecins.countBySpecialiteId(id) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette spécialité contient des médecins : suppression impossible");
        }
        specialites.delete(s);
    }
}
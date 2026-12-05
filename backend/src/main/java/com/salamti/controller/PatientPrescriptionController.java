package com.salamti.controller;

import com.salamti.dto.PrescriptionResponse;
import com.salamti.service.ConsultationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Le patient consulte ses prescriptions (US29). */
@RestController
@RequestMapping("/api/patient")
@RequiredArgsConstructor
public class PatientPrescriptionController {

    private final ConsultationService service;

    @GetMapping("/prescriptions")
    public List<PrescriptionResponse> prescriptions(Authentication auth) {
        return service.prescriptionsDuPatient(auth.getName());
    }
}

package com.hireflow.controller;

import com.hireflow.dto.Dtos.ApplicationResponse;
import com.hireflow.dto.Dtos.StatusUpdateRequest;
import com.hireflow.service.ApplicationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@SecurityRequirement(name = "bearerAuth")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /** Candidate: my applications and their current status. */
    @GetMapping("/me")
    public List<ApplicationResponse> mine(Authentication auth) {
        return applicationService.myApplications(auth.getName());
    }

    /** HR: move an application through the pipeline (APPLIED -> SHORTLISTED -> INTERVIEW -> SELECTED / REJECTED). */
    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody StatusUpdateRequest request,
                                            Authentication auth) {
        return applicationService.updateStatus(id, request.status(), auth.getName());
    }

    /** HR: download the candidate's resume. */
    @GetMapping("/{id}/resume")
    public ResponseEntity<Resource> resume(@PathVariable Long id, Authentication auth) {
        ApplicationService.ResumeFile file = applicationService.getResume(id, auth.getName());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.resource());
    }
}

package com.hireflow.controller;

import com.hireflow.dto.Dtos.ApplicationResponse;
import com.hireflow.dto.Dtos.JobRequest;
import com.hireflow.dto.Dtos.JobResponse;
import com.hireflow.service.ApplicationService;
import com.hireflow.service.JobService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
@SecurityRequirement(name = "bearerAuth")
public class JobController {

    private final JobService jobService;
    private final ApplicationService applicationService;

    public JobController(JobService jobService, ApplicationService applicationService) {
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    /** Public: anyone can browse open jobs. */
    @GetMapping
    public List<JobResponse> listOpen() {
        return jobService.listOpen();
    }

    /** HR: jobs I posted. */
    @GetMapping("/mine")
    public List<JobResponse> mine(Authentication auth) {
        return jobService.listMine(auth.getName());
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable Long id) {
        return jobService.get(id);
    }

    /** HR: post a new job. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse create(@Valid @RequestBody JobRequest request, Authentication auth) {
        return jobService.create(request, auth.getName());
    }

    /** HR: stop accepting applications. */
    @PatchMapping("/{id}/close")
    public JobResponse close(@PathVariable Long id, Authentication auth) {
        return jobService.close(id, auth.getName());
    }

    /** Candidate: apply with a PDF resume (multipart/form-data, field name "resume"). */
    @PostMapping(value = "/{id}/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@PathVariable Long id,
                                     @RequestParam("resume") MultipartFile resume,
                                     Authentication auth) {
        return applicationService.apply(id, auth.getName(), resume);
    }

    /** HR: applicants for my job, best resume match first. */
    @GetMapping("/{id}/applications")
    public List<ApplicationResponse> applications(@PathVariable Long id, Authentication auth) {
        return applicationService.forJob(id, auth.getName());
    }
}

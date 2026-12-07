package com.hireflow.service;

import com.hireflow.dto.Dtos.ApplicationResponse;
import com.hireflow.exception.ApiException;
import com.hireflow.model.ApplicationStatus;
import com.hireflow.model.Job;
import com.hireflow.model.JobApplication;
import com.hireflow.model.JobStatus;
import com.hireflow.model.User;
import com.hireflow.repository.ApplicationRepository;
import com.hireflow.repository.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class ApplicationService {

    public record ResumeFile(Resource resource, String fileName) {
    }

    private final ApplicationRepository applications;
    private final UserRepository users;
    private final JobService jobService;
    private final ResumeTextExtractor extractor;
    private final MatchService matchService;
    private final FileStorageService storage;
    private final NotificationService notifications;

    public ApplicationService(ApplicationRepository applications, UserRepository users, JobService jobService,
                              ResumeTextExtractor extractor, MatchService matchService,
                              FileStorageService storage, NotificationService notifications) {
        this.applications = applications;
        this.users = users;
        this.jobService = jobService;
        this.extractor = extractor;
        this.matchService = matchService;
        this.storage = storage;
        this.notifications = notifications;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, String candidateEmail, MultipartFile file) {
        Job job = jobService.findJob(jobId);
        if (job.getStatus() != JobStatus.OPEN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This job is closed");
        }
        User candidate = users.findByEmail(candidateEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (applications.existsByJobAndCandidate(job, candidate)) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already applied to this job");
        }
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please attach your resume as a PDF");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the uploaded file");
        }
        // Check the real file content, not just the extension: every PDF starts with "%PDF".
        if (bytes.length < 5 || !new String(bytes, 0, 4, StandardCharsets.US_ASCII).equals("%PDF")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF resumes are accepted");
        }

        String text = extractor.extract(bytes);
        MatchService.MatchResult result = matchService.match(text, JobService.parseSkills(job.getRequiredSkills()));

        JobApplication application = new JobApplication();
        application.setJob(job);
        application.setCandidate(candidate);
        application.setStoredFileName(storage.save(bytes));
        application.setOriginalFileName(safeFileName(file.getOriginalFilename()));
        application.setMatchScore(result.score());
        application.setMatchedSkills(String.join(",", result.matched()));
        applications.save(application);

        notifications.applicationReceived(application);
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> myApplications(String candidateEmail) {
        User candidate = users.findByEmail(candidateEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        return applications.findByCandidateOrderByAppliedAtDesc(candidate).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> forJob(Long jobId, String hrEmail) {
        Job job = jobService.findJob(jobId);
        jobService.requireOwner(job, hrEmail);
        return applications.findByJobOrderByMatchScoreDescAppliedAtAsc(job).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ApplicationResponse updateStatus(Long applicationId, ApplicationStatus status, String hrEmail) {
        JobApplication application = findApplication(applicationId);
        jobService.requireOwner(application.getJob(), hrEmail);
        application.setStatus(status);
        applications.save(application);
        notifications.statusChanged(application);
        return toResponse(application);
    }

    @Transactional(readOnly = true)
    public ResumeFile getResume(Long applicationId, String hrEmail) {
        JobApplication application = findApplication(applicationId);
        jobService.requireOwner(application.getJob(), hrEmail);
        return new ResumeFile(storage.load(application.getStoredFileName()), application.getOriginalFileName());
    }

    private JobApplication findApplication(Long id) {
        return applications.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found"));
    }

    private String safeFileName(String name) {
        if (name == null || name.isBlank()) {
            return "resume.pdf";
        }
        String cleaned = name.replaceAll("[^a-zA-Z0-9._ -]", "_");
        return cleaned.toLowerCase(Locale.ROOT).endsWith(".pdf") ? cleaned : cleaned + ".pdf";
    }

    private ApplicationResponse toResponse(JobApplication a) {
        List<String> matched = JobService.parseSkills(a.getMatchedSkills());
        List<String> missing = JobService.parseSkills(a.getJob().getRequiredSkills()).stream()
                .filter(skill -> matched.stream().noneMatch(m -> m.equalsIgnoreCase(skill)))
                .toList();
        return new ApplicationResponse(a.getId(), a.getJob().getId(), a.getJob().getTitle(),
                a.getCandidate().getName(), a.getCandidate().getEmail(), a.getMatchScore(),
                matched, missing, a.getStatus().name(), a.getAppliedAt(), a.getOriginalFileName());
    }
}

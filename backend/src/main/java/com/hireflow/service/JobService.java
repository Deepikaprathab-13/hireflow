package com.hireflow.service;

import com.hireflow.dto.Dtos.JobRequest;
import com.hireflow.dto.Dtos.JobResponse;
import com.hireflow.exception.ApiException;
import com.hireflow.model.Job;
import com.hireflow.model.JobStatus;
import com.hireflow.model.User;
import com.hireflow.repository.JobRepository;
import com.hireflow.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
public class JobService {

    private final JobRepository jobs;
    private final UserRepository users;

    public JobService(JobRepository jobs, UserRepository users) {
        this.jobs = jobs;
        this.users = users;
    }

    @Transactional
    public JobResponse create(JobRequest request, String hrEmail) {
        User hr = findUser(hrEmail);
        List<String> skills = cleanSkills(request.requiredSkills());
        if (skills.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add at least one required skill");
        }
        Job job = new Job();
        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setLocation(request.location() == null ? null : request.location().trim());
        job.setRequiredSkills(String.join(",", skills));
        job.setCreatedBy(hr);
        return toResponse(jobs.save(job));
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listOpen() {
        return jobs.findByStatusOrderByCreatedAtDesc(JobStatus.OPEN).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listMine(String hrEmail) {
        return jobs.findByCreatedByOrderByCreatedAtDesc(findUser(hrEmail)).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse get(Long id) {
        return toResponse(findJob(id));
    }

    @Transactional
    public JobResponse close(Long id, String hrEmail) {
        Job job = findJob(id);
        requireOwner(job, hrEmail);
        job.setStatus(JobStatus.CLOSED);
        return toResponse(jobs.save(job));
    }

    // ---- helpers shared with ApplicationService ----

    public Job findJob(Long id) {
        return jobs.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job not found"));
    }

    /** Object-level security: an HR user can only manage jobs they created. */
    public void requireOwner(Job job, String hrEmail) {
        if (!job.getCreatedBy().getEmail().equalsIgnoreCase(hrEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only manage your own jobs");
        }
    }

    public static List<String> parseSkills(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private List<String> cleanSkills(List<String> skills) {
        if (skills == null) {
            return List.of();
        }
        return skills.stream()
                .filter(s -> s != null)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.replace(",", " "))
                .distinct()
                .toList();
    }

    private User findUser(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private JobResponse toResponse(Job job) {
        return new JobResponse(job.getId(), job.getTitle(), job.getDescription(), job.getLocation(),
                parseSkills(job.getRequiredSkills()), job.getStatus().name(),
                job.getCreatedBy().getName(), job.getCreatedAt());
    }
}

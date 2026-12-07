package com.hireflow.config;

import com.hireflow.model.Job;
import com.hireflow.model.Role;
import com.hireflow.model.User;
import com.hireflow.repository.JobRepository;
import com.hireflow.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates demo accounts and sample jobs on first start (only when the database is empty).
 * HR accounts cannot be created through public sign-up, so we seed one here.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final JobRepository jobs;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DataSeeder(UserRepository users, JobRepository jobs, PasswordEncoder encoder,
                      @Value("${app.seed-demo-data:true}") boolean enabled) {
        this.users = users;
        this.jobs = jobs;
        this.encoder = encoder;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled || users.count() > 0) {
            return;
        }
        User hr = users.save(new User("Demo HR", "hr@hireflow.dev", encoder.encode("Hr@12345"), Role.HR));
        users.save(new User("Demo Candidate", "candidate@hireflow.dev", encoder.encode("Candidate@123"), Role.CANDIDATE));

        jobs.save(newJob(hr, "Java Full Stack Developer", "Chennai",
                "Build REST APIs and React interfaces for our product team.",
                "java,spring boot,react,mysql,rest,git"));
        jobs.save(newJob(hr, "Backend Developer (Java)", "Bangalore",
                "Design microservices and own backend features end to end.",
                "java,spring boot,microservices,docker,junit,sql"));
        jobs.save(newJob(hr, "Junior Software Engineer", "Remote",
                "Work with senior engineers on web applications.",
                "java,javascript,html,css,sql,git"));

        log.info("Seeded demo data. HR: hr@hireflow.dev / Hr@12345 | Candidate: candidate@hireflow.dev / Candidate@123");
    }

    private Job newJob(User hr, String title, String location, String description, String skills) {
        Job job = new Job();
        job.setTitle(title);
        job.setLocation(location);
        job.setDescription(description);
        job.setRequiredSkills(skills);
        job.setCreatedBy(hr);
        return job;
    }
}

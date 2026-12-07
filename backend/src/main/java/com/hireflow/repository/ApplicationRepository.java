package com.hireflow.repository;

import com.hireflow.model.Job;
import com.hireflow.model.JobApplication;
import com.hireflow.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<JobApplication, Long> {
    boolean existsByJobAndCandidate(Job job, User candidate);

    List<JobApplication> findByCandidateOrderByAppliedAtDesc(User candidate);

    /** Best match first, so HR sees the strongest resumes at the top. */
    List<JobApplication> findByJobOrderByMatchScoreDescAppliedAtAsc(Job job);
}

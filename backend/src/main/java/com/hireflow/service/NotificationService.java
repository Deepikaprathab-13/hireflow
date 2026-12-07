package com.hireflow.service;

import com.hireflow.model.JobApplication;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Email notifications. For the demo these are written to the log, so no mail server is needed.
 * To send real emails, add spring-boot-starter-mail and call JavaMailSender in these two methods.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void applicationReceived(JobApplication application) {
        log.info("[EMAIL] To: {} | Subject: Application received for '{}'",
                application.getCandidate().getEmail(), application.getJob().getTitle());
        log.info("[EMAIL] To: {} | Subject: New application from {} (match {}%)",
                application.getJob().getCreatedBy().getEmail(),
                application.getCandidate().getName(), application.getMatchScore());
    }

    public void statusChanged(JobApplication application) {
        log.info("[EMAIL] To: {} | Subject: Your application for '{}' is now {}",
                application.getCandidate().getEmail(), application.getJob().getTitle(),
                application.getStatus());
    }
}

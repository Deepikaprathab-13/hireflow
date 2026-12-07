package com.hireflow.service;

import com.hireflow.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/** Saves uploaded resumes on disk under a random name, so users cannot overwrite or guess files. */
@Service
public class FileStorageService {

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create upload directory " + root, ex);
        }
    }

    public String save(byte[] data) {
        String storedName = UUID.randomUUID() + ".pdf";
        try {
            Files.write(root.resolve(storedName), data);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the resume file");
        }
        return storedName;
    }

    public Resource load(String storedName) {
        Path file = root.resolve(storedName).normalize();
        if (!file.startsWith(root) || !Files.exists(file)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Resume file not found");
        }
        try {
            return new UrlResource(file.toUri());
        } catch (MalformedURLException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Resume file not found");
        }
    }
}

package com.hireflow.service;

import com.hireflow.exception.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Reads the text out of a PDF resume using Apache PDFBox. */
@Component
public class ResumeTextExtractor {

    public String extract(byte[] pdfBytes) {
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            return new PDFTextStripper().getText(document);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Could not read this PDF. Please upload a text-based PDF resume (not a scanned image).");
        }
    }
}

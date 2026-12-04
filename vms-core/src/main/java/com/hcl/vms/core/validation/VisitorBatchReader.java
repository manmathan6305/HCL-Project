package com.hcl.vms.core.validation;

import com.hcl.vms.core.exception.VisitorImportException;
import com.hcl.vms.core.model.Visitor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses CSV visitor records using {@code try-with-resources} and wraps I/O or format errors
 * into {@link VisitorImportException} without swallowing underlying causes.
 */
public class VisitorBatchReader {

    private static final int EXPECTED_COLUMN_COUNT = 6;

    /**
     * Reads visitor rows formatted as {@code id,fullName,email,phone,company,governmentIdNumber}.
     *
     * @param source character stream containing CSV visitor rows
     * @return validated list of {@link Visitor} instances
     * @throws VisitorImportException if reading fails or any row is malformed
     */
    public List<Visitor> readAll(Reader source) throws VisitorImportException {
        if (source == null) {
            throw new VisitorImportException(0, "Reader source must not be null");
        }

        List<Visitor> visitors = new ArrayList<>();
        int lineNumber = 0;

        try (BufferedReader reader = new BufferedReader(source)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || (lineNumber == 1 && trimmed.toLowerCase().startsWith("id,"))) {
                    continue;
                }
                visitors.add(parseVisitorLine(trimmed, lineNumber));
            }
            return visitors;
        } catch (IOException ioEx) {
            throw new VisitorImportException(lineNumber, "I/O failure while reading visitor CSV", ioEx);
        }
    }

    private Visitor parseVisitorLine(String line, int lineNumber) throws VisitorImportException {
        String[] parts = line.split(",", -1);
        if (parts.length != EXPECTED_COLUMN_COUNT) {
            throw new VisitorImportException(
                    lineNumber,
                    "Expected " + EXPECTED_COLUMN_COUNT + " CSV columns but found " + parts.length);
        }
        try {
            long id = Long.parseLong(parts[0].trim());
            return new Visitor(
                    id,
                    parts[1].trim(),
                    parts[2].trim(),
                    parts[3].trim(),
                    parts[4].trim(),
                    parts[5].trim());
        } catch (RuntimeException ex) {
            throw new VisitorImportException(lineNumber, "Invalid visitor data: " + ex.getMessage(), ex);
        }
    }
}

package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.exception.DocumentProcessingException;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class TextExtractionService {

    private static final Logger log = LoggerFactory.getLogger(TextExtractionService.class);

    public String extractText(final MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new DocumentProcessingException("File must not be null or empty");
        }
        log.info("Extracting text from file: {}", file.getOriginalFilename());
        try {
            final Tika tika = new Tika();
            return tika.parseToString(file.getInputStream());
        } catch (IOException | TikaException e) {
            throw new DocumentProcessingException(
                    "Failed to extract text from file: " + file.getOriginalFilename(), e);
        }
    }
}

package de.ragnarok.ingestion.service;

import de.ragnarok.ingestion.entity.DocumentEntity;
import de.ragnarok.ingestion.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;

    @Transactional(readOnly = true)
    public Page<DocumentEntity> listDocuments(final String search, final int page, final int size) {
        final PageRequest pageable = PageRequest.of(page, size, Sort.by("filename").ascending());
        if (search == null || search.isBlank()) {
            return documentRepository.findAll(pageable);
        }
        return documentRepository.findByFilenameOrSummaryContaining(search.trim(), pageable);
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getStats() {
        return Map.of("totalDocuments", documentRepository.count());
    }
}

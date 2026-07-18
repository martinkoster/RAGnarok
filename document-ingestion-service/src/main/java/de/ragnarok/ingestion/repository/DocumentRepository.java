package de.ragnarok.ingestion.repository;

import de.ragnarok.ingestion.entity.DocumentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentRepository extends JpaRepository<DocumentEntity, String> {

    @Query("SELECT d FROM DocumentEntity d WHERE " +
           "LOWER(d.filename) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR (d.summary IS NOT NULL AND LOWER(d.summary) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<DocumentEntity> findByFilenameOrSummaryContaining(
            @Param("search") String search,
            Pageable pageable);
}

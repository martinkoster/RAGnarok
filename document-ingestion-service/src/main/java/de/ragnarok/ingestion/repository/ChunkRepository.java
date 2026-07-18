package de.ragnarok.ingestion.repository;

import de.ragnarok.ingestion.entity.ChunkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChunkRepository extends JpaRepository<ChunkEntity, String> {

    void deleteByDocumentId(String documentId);
}

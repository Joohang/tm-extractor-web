package com.master.auto.tm_extractor_web.repository;

import com.master.auto.tm_extractor_web.entity.ExtractionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ExtractionRepository extends JpaRepository<ExtractionResult, Long> {
}

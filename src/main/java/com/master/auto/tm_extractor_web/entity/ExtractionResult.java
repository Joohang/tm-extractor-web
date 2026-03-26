package com.master.auto.tm_extractor_web.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor
public class ExtractionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fileName;
    private int count;

    @ElementCollection
    @CollectionTable(name = "extracted_number", joinColumns = @JoinColumn(name = "extraction_id"))
    private Set<String> phoneNumbers;

    private LocalDateTime createdAt;

    public ExtractionResult(String fileName, int count, Set<String> phoneNumbers) {
        this.fileName = fileName;
        this.count = count;
        this.phoneNumbers = phoneNumbers;
        this.createdAt = LocalDateTime.now();
    }
}

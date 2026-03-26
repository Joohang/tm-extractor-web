# DB파트
## Entity - ExtractionResult
```java
package com.master.auto.tm_extractor_web.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor // 기본 생성자 필수
public class ExtractionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;    // 자동 증가하는 PK
    private String fileName; // 업로드된 파일명
    private int count;  // 추출된 번호 총 개수

    @ElementCollection    // 번호 리스트를 별도 테이블(1:N)로 자동 매핑해주는 어노테이션
    @CollectionTable(name = "extracted_number", joinColumns = @JoinColumn(name = "extraction_id"))
    private Set<String> phoneNumbers; // 추출된 번호 Set

    private LocalDateTime createdAt;  // 생성 시간

    // 비즈니스 로직용 생성자
    public ExtractionResult(String fileName, int count, Set<String> phoneNumbers) {
        this.fileName = fileName;
        this.count = count;
        this.phoneNumbers = phoneNumbers;
        this.createdAt = LocalDateTime.now();
    }
}
```
## Repository - ExtractionRepository
```java
package com.master.auto.tm_extractor_web.repository;

import com.master.auto.tm_extractor_web.entity.ExtractionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ExtractionRepository extends JpaRepository<ExtractionResult, Long> {
}

```

# 조립
controller의 ExtracController파일에 extractionRepository 주입하고 결과물 save 로직 추가
```java
package com.master.auto.tm_extractor_web.controller;

import com.master.auto.tm_extractor_web.dto.ExtractorResponse;
import com.master.auto.tm_extractor_web.entity.ExtractionResult;
import com.master.auto.tm_extractor_web.repository.ExtractionRepository;
import com.master.auto.tm_extractor_web.service.OcrService;
import com.master.auto.tm_extractor_web.service.PhoneExtractorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Set;

@RestController
@RequestMapping("/api/extract")
@RequiredArgsConstructor
public class ExtractController {
    private final OcrService ocrService;
    private final PhoneExtractorService phoneExtractorService;
    private final ExtractionRepository extractionRepository;

    @PostMapping
    public ResponseEntity<ExtractorResponse> extractNumbers(@RequestParam("file")MultipartFile file) throws IOException {

        // 파일이 없을 경우 컷[방어 코드]
        if(file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        File tempFile = File.createTempFile("upload_", file.getOriginalFilename());
        file.transferTo(tempFile);

        try {
            // 번호 추출
            String fullText = ocrService.scanAny(tempFile);
            Set<String> numbers = phoneExtractorService.extract(fullText);

            // 추출 결과 Entity에 담기
            ExtractionResult result = new ExtractionResult(
                    file.getOriginalFilename(),
                    numbers.size(),
                    numbers
            );

            // DB에 저장
            extractionRepository.save(result);
            
            // 결과를 화면(JSON)으로 응답
            ExtractorResponse response = new ExtractorResponse(
                    file.getOriginalFilename(),
                    numbers.size(),
                    numbers
            );
            return ResponseEntity.ok(response);
        } finally {
            if (tempFile.exists()) tempFile.delete();
        }
    }
}

```
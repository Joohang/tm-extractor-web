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
        if(file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        File tempFile = File.createTempFile("upload_", file.getOriginalFilename());
        file.transferTo(tempFile);

        try {
            String fullText = ocrService.scanAny(tempFile);
            Set<String> numbers = phoneExtractorService.extract(fullText);
            ExtractionResult result = new ExtractionResult(
                    file.getOriginalFilename(),
                    numbers.size(),
                    numbers
            );
            extractionRepository.save(result);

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

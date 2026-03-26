package com.master.auto.tm_extractor_web.service;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;

@Service
public class OcrService {
    private final Tesseract tesseract;

    public OcrService() {
        tesseract = new Tesseract();
        try {
            ClassPathResource resource = new ClassPathResource("tessdata");
            this.tesseract.setDatapath(resource.getFile().getAbsolutePath());
            this.tesseract.setLanguage("eng");
        } catch (IOException e) {
            throw new RuntimeException("Tesseract 데이터 경로 설정 실패" + e.getMessage());
        }

    }

    public String scanAny(File file) throws IOException {
        String fileName = file.getName().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            String content = scanPdf(file);
            if (content == null || content.trim().length() < 5) {
                System.out.println("텍스트 추출 실패 ");
                return  scanImage(file);
            }
            return content;
        } else if (isImage(fileName)) {
            return scanImage(file);
        }
        return "";
    }

    private boolean isImage(String fileName) {
        return fileName.endsWith(".jpg") || fileName.endsWith(".png") || fileName.endsWith(".jpeg");
    }

    public String scanImage(File imageFile) {
        try {
            return tesseract.doOCR(imageFile);
        } catch (Exception e) {
            return "OCR 스캔 중 오류 발생 : " + e.getMessage();
        }
    }

    public String scanPdf(File pdfFile) throws IOException {
        try(PDDocument document = PDDocument.load(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            return "PDF 읽기 중 오류 발생: " + e.getMessage();
        }
    }


}


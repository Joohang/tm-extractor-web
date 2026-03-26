# SpringBoot 프로젝트 생성
## 의존성 목록
```java
dependencies {
	// 1. Spring Boot Web (사용자 인터페이스)
	implementation 'org.springframework.boot:spring-boot-starter-web'

	// 2. Data Persistence (DB 연동)
	implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
	runtimeOnly 'com.mysql:mysql-connector-j'

	// 3. AWS Infrastructure (S3 연동)
	implementation 'io.awspring.cloud:spring-cloud-starter-aws:2.4.4'

	// 4. OCR Engine (핵심 로직 부품)
	implementation 'net.sourceforge.tess4j:tess4j:5.8.0'
	implementation 'org.apache.pdfbox:pdfbox:2.0.27'

	// 5. Developer Tools (생산성 향상)
	compileOnly 'org.projectlombok:lombok'
	annotationProcessor 'org.projectlombok:lombok'
	developmentOnly 'org.springframework.boot:spring-boot-devtools'

	// 6. Test (검증 도구)
	testImplementation 'org.springframework.boot:spring-boot-starter-test'
	testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}
```
## 폴더 구조
1. controller : 사용자의 웹 요청(파일 업로드 등)을 제일 먼저 받아서 적절한 서비스로 전달하는 곳
2. service(메인) : Java의 핵심 로직이었던 OrcEngine과 PhoneExtractor가 스프링의 옷을 입을 곳
3. dto : 사용자가 올린 파일 정보나, 우리가 추출해서 화면에 보여줄 번호 리스트를 담아 나르는 객체 모임
4. entity : RDS테이블과 1:1로 매칭될 자바 객체들 정의
5. repository : 추출된 번호를 RDS에 저장하고 불러오는 실제 인터페이스
6. config : Tesseract 경로나 S3 설정 등을 스프링이 인식하게 세팅하는 곳

# Service 패키지 
## OcrEngine 클래스
```java
package com.master.auto.tm_extractor_web.service;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;

@Service    // 1. 스프링이 관리하는 '서비스 빈'으로 등록! (이제 @Autowired로 어디서든 부를 수 있음)
public class OcrService {
    private final Tesseract tesseract;

    public OcrService() {
        tesseract = new Tesseract();
        try {
            // 2. 경로 수정 : Classpath 상의 리소스를 동적으로 찾음(배포 환경 대응)
            ClassPathResource resource = new ClassPathResource("tessdata");
            // 로컬 개발 환경에서는 getFile()이 작동, 추후 jar 배포 시에는 수정 필요 
            this.tesseract.setDatapath(resource.getFile().getAbsolutePath());
            this.tesseract.setLanguage("eng");
        } catch (IOException e) {
            throw new RuntimeException("Tesseract 데이터 경로 설정 실패" + e.getMessage());
        }

    }
    // 3. String 대신 직접 File 객체를 받는 구조로 단순화(컨트롤러에서 파일을 넘겨줄 예정)
    public String scanAny(File file) throws IOException {
        String fileName = file.getName().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            String content = scanPdf(file);
            // 텍스트가 없거나 너무 적으면(이미지형 PDF) OCR 가동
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
        // 4. PDFBox 2.0.x 버전의 표준 로딩 방식 적용
        try(PDDocument document = PDDocument.load(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            return "PDF 읽기 중 오류 발생: " + e.getMessage();
        }
    }


}
```
## PhoneExtracorService 클래스
```java
package com.master.auto.tm_extractor_web.service;

import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PhoneExtractorService {
    private static final String REGEX = "(010|011|016|017|018|019)-?(\\d{3,4})-?(\\d{4})";

    public Set<String> extract(String text) {
        Set<String> phoneNumbers = new HashSet<>();
        if (text == null || text.isEmpty()) return phoneNumbers;

        Pattern pattern = Pattern.compile(REGEX);
        Matcher matcher = pattern.matcher(text);

        while (matcher.find()) {
            String rawNum = matcher.group();
            String cleanNum = rawNum.replaceAll("[^0-9]", "");

            if (isValidLength(cleanNum) && isValidPrefix(cleanNum)) {
                phoneNumbers.add(formatNumber(cleanNum));
            }
        }
        return phoneNumbers;
    }

    private boolean isValidPrefix(String num) {
        return num.startsWith("010") || num.startsWith("011") ||
                num.startsWith("016") || num.startsWith("017") ||
                num.startsWith("018") || num.startsWith("019");
    }

    private boolean isValidLength(String num) {
        return num.length() == 10 || num.length() == 11;
    }

    private String formatNumber(String num) {
        if (num.length() == 11) {
            return num.substring(0, 3) + "-" + num.substring(3, 7) + "-" + num.substring(7);
        } else if (num.length() == 10) {
            return num.substring(0, 3) + "-" + num.substring(3, 6) + "-" + num.substring(6);
        }
        return num;
    }
}
```
# Controller & DTO 패키지
사용자가 파일을 던졌을 때, 그걸 받아서 서비스들엑 일을 시킬 입구 
## DTO
- 추출된 번호 리스트를 예쁘게 포장해서 응답할 ExtractorResponse 등
```java
package com.master.auto.tm_extractor_web.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

@Getter
@AllArgsConstructor // 모든 필드를 파라미터로 받는 생성자 자동생성
public class ExtractorResponse {
    private String fileName;
    private int count;    // 추출된 번호 개수
    private Set<String> phoneNumbers; // 추출된 번호 Set
}
```
## Controller
- POST메서드 -> OcrService에서 PhoneExtractorService 순서대로 연결
```java
package com.master.auto.tm_extractor_web.controller;

import com.master.auto.tm_extractor_web.dto.ExtractorResponse;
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
@RequiredArgsConstructor // final이 붙은 필드(Service들)를 자동으로 주입(Bean 주입)
public class ExtractController {
    private final OcrService ocrService;
    private final PhoneExtractorService phoneExtractorService;

    @PostMapping
    public ResponseEntity<ExtractorResponse> extractNumbers(@RequestParam("file")MultipartFile file) throws IOException {
        // 1. 임시 파일 생성(MultipartFile을 File 객체로 변환)
        File tempFile = File.createTempFile("upload_", file.getOriginalFilename());
        file.transferTo(tempFile);

        try {
            // 2. OCR 서비스로 텍스트 추출
            String fullText = ocrService.scanAny(tempFile);
            // 3. 번호 추출 서비스로 번호만 추출
            Set<String> numbers = phoneExtractorService.extract(fullText);
            // 4. 결과를 DTO에 담아 응답
            ExtractorResponse response = new ExtractorResponse(
                    file.getOriginalFilename(),
                    numbers.size(),
                    numbers
            );
            return ResponseEntity.ok(response);
        } finally {
            // 사용 후 임시 파일 삭제(서버 용량 관리)
            if (tempFile.exists()) tempFile.delete();
        }
    }
}
```

### MultipartFile
HTTP 요청에서 전송된 멀티파트 파일(이미지, PDF, 영상 등)을 스프링에서 다루기 위해 제공하는 인터페이스.
웹에서 데이터를 보낼 때 보통 텍스트는 금방 가지만, 파일은 용량이 크다. 그래서 파일을 여러 개의 **부분(Part)**으로 쪼개서 보내기 때문에 '멀티파트'라고 부른다.
- 핵심 메서드
  - getName() : 파라미터 이름(예 : file)
  - getOriginalFilename() : 사용자가 올린 실제 파일 이름 (예: tm_list.pdf)
  - getContentType() : 파일의 종류(예: application/pdf)
  - getSize() : 파일 용량(byte 단위)
  - isEmpty() : 파일이 실제로 들어있는지 확인(방어 코드 짤 때 필수)
  - trasferTo(File dest) : 받은 파일을 실제 서버의 특정 경로로 저장하거나 변환할 때 사용
- 작동 원리
  1. 클라이언트가 파일을 쪼개서 서버로 던짐
  2. 스프링부트의 DispatcherServlet이 이 요청을 가로채서 조각난 파일임을 판단.
  3. MultipartResolver가 이 조각들을 다시 합쳐서 우리가 쓰기 편한 MultipartFile 객체로 만들어 컨트롤러에 전달.

# DB없이 테스트
## Application 설정
```java
package com.master.auto.tm_extractor_web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class TmExtractorWebApplication {

	public static void main(String[] args) {
		SpringApplication.run(TmExtractorWebApplication.class, args);
	}

}
```
`@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})` => 일단 DB없이 가보자는 설정

## POST맨 POST 테스트 
![alt text](image.png) 
위 이미지는 `/api/extract` 컨트롤러 파일에 입력해둔 엔드포인트로 더미 데이터를 입력한 결과.

- 무결성 검사 결과 :
  - 중복된 번호 통합 확인
  - 오래된 번호 정확한 양식으로 출력 확인
  - 노이즈가 있는 번호들에서도 정확한 양식 출력 확인

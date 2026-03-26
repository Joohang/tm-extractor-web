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


package com.master.auto.tm_extractor_web.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

@Getter
@AllArgsConstructor
public class ExtractorResponse {
    private String fileName;
    private int count;
    private Set<String> phoneNumbers;
}

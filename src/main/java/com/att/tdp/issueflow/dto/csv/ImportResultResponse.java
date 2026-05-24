package com.att.tdp.issueflow.dto.csv;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ImportResultResponse {

    private int created;
    private int failed;
    private List<String> errors;
}

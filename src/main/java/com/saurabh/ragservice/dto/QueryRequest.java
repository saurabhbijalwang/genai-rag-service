package com.saurabh.ragservice.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QueryRequest {
    private String question;
    private int maxResults;  // max relevant chunks to retrieve (default: 3)
}

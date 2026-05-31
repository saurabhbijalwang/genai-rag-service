package com.saurabh.ragservice.dto;

import lombok.*;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QueryResponse {
    private String question;
    private String answer;
    private List<String> sourceSections;   // relevant doc chunks used
    private boolean fromCache;
    private long responseTimeMs;
}

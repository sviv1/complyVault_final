package com.Project1.Search.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data
public class SearchRequest {
    // General search
    private String keyword;
    @NotBlank(message = "tenantId is required")
    private String tenantId;
    private boolean exactMatch = false;

    // Message fields
    private String messageId;
    private String sender;
    private String subject;
    private String body;
    private String network;
    private String team;
    private List<String> recipients;
    private String rawFileRef;

    // Optional list filters
    private List<String> networks;
    private List<String> teams;
    private List<String> senders;

    // Date range
    private Instant startDate;
    private Instant endDate;

    // Pagination and sorting
    @Min(value = 0, message = "page must be >= 0")
    private int page = 0;
    @Min(value = 1, message = "size must be >= 1")
    @Max(value = 100, message = "size must be <= 100")
    private int size = 20;
    private String sortBy = "timestamp";
    private boolean sortAsc = false;
}
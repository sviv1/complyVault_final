package com.project_1.normalizer.Retention.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetentionProcessSummaryDto {
    private String startedAt;
    private String finishedAt;
    private int tenantsEvaluated;
    private int tenantsDeleted;
    private List<String> failedTenants;
}

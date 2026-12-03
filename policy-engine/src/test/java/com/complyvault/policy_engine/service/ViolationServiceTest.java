package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.Mapper.ViolationMapper;
import com.complyvault.policy_engine.db.ViolationEntity;
import com.complyvault.policy_engine.db.ViolationRepository;
import com.complyvault.policy_engine.model.Violation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ViolationServiceTest {

    @Mock
    private ViolationRepository violationRepository;
    @Mock
    private ViolationMapper violationMapper;

    private ViolationService service;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        service = new ViolationService(violationRepository, violationMapper);
    }

    @Test
    void list_withoutStatus_returnsAllForTenant() {
        String tenant = "t-1";
        var e = ViolationEntity.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant)
                .messageId("m1")
                .ruleId("R1")
                .field("subject")
                .description("desc")
                .network("email")
                .detectedAt(Instant.now())
                .status(ViolationEntity.Status.FLAGGED)
                .build();

        when(violationRepository.findByTenantId(tenant)).thenReturn(List.of(e));
        when(violationMapper.toDto(e)).thenReturn(
                Violation.builder()
                        .id(e.getId())
                        .tenantId(tenant)
                        .messageId("m1")
                        .ruleId("R1")
                        .field("subject")
                        .description("desc")
                        .detectedAt(e.getDetectedAt())
                        .build());

        List<Violation> out = service.list(tenant, null);
        assertThat(out).hasSize(1);
        assertThat(out.get(0).getRuleId()).isEqualTo("R1");
    }

    @Test
    void markAsReviewed_updatesStatusAndReturnsDto() {
        String tenant = "t-1";
        UUID id = UUID.randomUUID();
        var existing = ViolationEntity.builder()
                .id(id)
                .tenantId(tenant)
                .messageId("m1")
                .ruleId("R1")
                .field("subject")
                .description("desc")
                .network("email")
                .detectedAt(Instant.now())
                .status(ViolationEntity.Status.FLAGGED)
                .build();

        when(violationRepository.findByTenantIdAndId(tenant, id)).thenReturn(Optional.of(existing));
        when(violationRepository.save(any(ViolationEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(violationMapper.toDto(any(ViolationEntity.class))).thenAnswer(inv -> {
            ViolationEntity ve = inv.getArgument(0);
            return Violation.builder()
                    .id(ve.getId())
                    .tenantId(ve.getTenantId())
                    .messageId(ve.getMessageId())
                    .ruleId(ve.getRuleId())
                    .field(ve.getField())
                    .description(ve.getDescription())
                    .detectedAt(ve.getDetectedAt())
                    .build();
        });

        Violation out = service.markAsReviewed(tenant, id);
        assertThat(out.getId()).isEqualTo(id);
        verify(violationRepository).save(argThat(v -> v.getStatus() == ViolationEntity.Status.REVIEWED));
    }
}

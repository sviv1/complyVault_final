package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.Mapper.PolicyMapper;
import com.complyvault.policy_engine.db.PolicyEntity;
import com.complyvault.policy_engine.db.PolicyRepository;
import com.complyvault.policy_engine.model.policy.Policy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PolicyServiceImplTest {

    @Mock
    private PolicyRepository policyRepository;
    @Mock
    private PolicyMapper policyMapper;

    private PolicyServiceImpl service;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        service = new PolicyServiceImpl(policyRepository, policyMapper);
    }

    @Test
    void listAll_returnsMappedPolicies() {
        PolicyEntity e = new PolicyEntity();
        e.setRuleId("R1");
        when(policyRepository.findAll()).thenReturn(List.of(e));
        Policy dto = new Policy();
        dto.setRuleId("R1");
        when(policyMapper.toPolicy(e)).thenReturn(dto);

        List<Policy> out = service.listAll();
        assertThat(out).hasSize(1);
        assertThat(out.get(0).getRuleId()).isEqualTo("R1");
    }

    @Test
    void create_persistsEntityAndReturnsDto() {
        Policy in = new Policy();
        in.setRuleId("R2");
        PolicyEntity mapped = new PolicyEntity();
        mapped.setRuleId("R2");
        PolicyEntity saved = new PolicyEntity();
        saved.setRuleId("R2");

        when(policyMapper.toPolicyEntity(in)).thenReturn(mapped);
        when(policyRepository.save(mapped)).thenReturn(saved);
        when(policyMapper.toPolicy(saved)).thenReturn(in);

        Policy out = service.create(in);
        assertThat(out.getRuleId()).isEqualTo("R2");
    }

    @Test
    void update_whenFound_updatesAndReturns() {
        String id = "00000000-0000-0000-0000-000000000001";
        PolicyEntity existing = new PolicyEntity();
        existing.setRuleId(id);
        when(policyRepository.findByRuleId(id)).thenReturn(Optional.of(existing));
        when(policyRepository.save(any(PolicyEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(policyMapper.toPolicy(any(PolicyEntity.class))).thenReturn(new Policy());

        Policy input = new Policy();
        input.setRuleId(id);
        input.setVersion(1);
        input.setType(Policy.PolicyType.REGEX);
        Policy.When whenBlock = new Policy.When();
        whenBlock.setNetworkEquals("email");
        input.setWhen(whenBlock);
        input.setField("subject");
        input.setPattern("foo");
        input.setDescription("desc");
        Policy out = service.update(id, input);
        assertThat(out).isNotNull();
        verify(policyRepository).save(any(PolicyEntity.class));
    }

    @Test
    void findById_whenMissing_throws() {
        String id = "00000000-0000-0000-0000-000000000002";
        when(policyRepository.findByRuleId(id)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.findById(id));
    }

    @Test
    void setEnabled_updatesFlag() {
        String id = "00000000-0000-0000-0000-000000000003";
        PolicyEntity existing = new PolicyEntity();
        existing.setRuleId(id);
        when(policyRepository.findByRuleId(id)).thenReturn(Optional.of(existing));

        service.setEnabled(id, true);
        verify(policyRepository).save(existing);
        assertThat(existing.getEnabled()).isTrue();
    }
}

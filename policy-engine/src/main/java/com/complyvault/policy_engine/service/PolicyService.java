package com.complyvault.policy_engine.service;

import com.complyvault.policy_engine.db.PolicyEntity;
import com.complyvault.policy_engine.Exceptions.PolicyNotFoundException;
//import com.complyvault.policy_engine.exceptions.PolicyNotFoundException;

import com.complyvault.policy_engine.model.policy.Policy;

import java.util.List;

public interface PolicyService {
    List<Policy> listAll();
    Policy create(Policy policy);
    Policy update(String policyId, Policy policy);
    Policy findById(String policyId) throws PolicyNotFoundException;
    void setEnabled(String policyId, boolean enabled);
    void delete(String policyId);
}
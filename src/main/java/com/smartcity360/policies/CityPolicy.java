package com.smartcity360.policies;

import com.smartcity360.common.BaseEntity;
import jakarta.persistence.*;

/**
 * Feature E: City Policy Entity representing municipal automation rules.
 */
@Entity
@Table(name = "city_policies")
public class CityPolicy extends BaseEntity {

    @Column(name = "policy_code", nullable = false, unique = true, length = 50)
    private String policyCode;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "policy_type", nullable = false, length = 50)
    private String policyType;

    @Column(name = "dsl_expression", nullable = false, columnDefinition = "TEXT")
    private String dslExpression;

    @Column(name = "is_enabled", nullable = false)
    private boolean enabled = true;

    public CityPolicy() {
    }

    public CityPolicy(String policyCode, String title, String policyType, String dslExpression, boolean enabled) {
        this.policyCode = policyCode;
        this.title = title;
        this.policyType = policyType;
        this.dslExpression = dslExpression;
        this.enabled = enabled;
    }

    public String getPolicyCode() {
        return policyCode;
    }

    public void setPolicyCode(String policyCode) {
        this.policyCode = policyCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPolicyType() {
        return policyType;
    }

    public void setPolicyType(String policyType) {
        this.policyType = policyType;
    }

    public String getDslExpression() {
        return dslExpression;
    }

    public void setDslExpression(String dslExpression) {
        this.dslExpression = dslExpression;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}

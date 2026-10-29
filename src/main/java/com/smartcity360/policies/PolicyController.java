package com.smartcity360.policies;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Feature E: JSF Managed Bean for Municipal Policy DSL Rule Interpreter & Evaluation Workbench.
 * Bound to /policies.xhtml view.
 */
@Named("policyController")
@RequestScoped
public class PolicyController implements Serializable {

    private static final long serialVersionUID = 1L;

    @Inject
    private PolicyInterpreterService policyService;

    // Evaluation inputs
    private String selectedRuleName = "NOISE_QUIET_HOURS";
    private String customExpression = "noise_level > 70 AND hour >= 22";

    // Simulated Sensor Telemetry
    private Double noiseLevel = 75.0;      // dB
    private Integer hour = 23;             // 24-hour clock
    private Double gridLoad = 88.0;        // %
    private Double ambientTemp = 32.5;     // Celsius
    private Integer aqi = 165;             // Air Quality Index
    private Double windSpeed = 6.2;        // km/h
    private Integer parkingHour = 14;      // Hour of day
    private Integer zoneOccupancy = 92;    // %
    private Double speed = 34.0;           // mph
    private Integer schoolHours = 1;       // 1 = Active, 0 = Inactive

    // New Policy Rule Form
    private String newRuleName = "HIGH_TEMP_VENTILATION";
    private String newRuleExpression = "ambient_temp > 35 AND humidity < 40";
    private String newRuleDescription = "Trigger industrial district exhaust and misting systems";

    // View State Cache
    private PolicyEvaluationResult lastResult;
    private List<PolicyEvaluationResult> allEvaluationResults;
    private List<PolicyRuleEntity> policyRules;

    @PostConstruct
    public void init() {
        loadRules();
    }

    public void loadRules() {
        this.policyRules = policyService.getAllRules();
    }

    /**
     * Action: Evaluates the currently selected saved policy rule against current sensor telemetry.
     */
    public void evaluateSelectedRule() {
        try {
            Map<String, Object> context = buildSensorContext();
            this.lastResult = policyService.evaluateRule(selectedRuleName, context);
            String summary = lastResult.ruleTriggered() ? "Rule Condition Satisfied (TRIGGERED)" : "Rule Condition Not Met";
            addMessage(lastResult.ruleTriggered() ? FacesMessage.SEVERITY_WARN : FacesMessage.SEVERITY_INFO,
                    summary, lastResult.explanation());
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Evaluation Error", e.getMessage());
        }
    }

    /**
     * Action: Evaluates an ad-hoc custom DSL expression entered by the municipal operator.
     */
    public void evaluateCustomRule() {
        try {
            Map<String, Object> context = buildSensorContext();
            this.lastResult = policyService.evaluateExpression(customExpression, context);
            String summary = lastResult.ruleTriggered() ? "Custom Rule Triggered" : "Custom Rule Not Triggered";
            addMessage(lastResult.ruleTriggered() ? FacesMessage.SEVERITY_WARN : FacesMessage.SEVERITY_INFO,
                    summary, lastResult.explanation());
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "DSL Syntax / Evaluation Error", e.getMessage());
        }
    }

    /**
     * Action: Evaluates all registered database policy rules at once against the telemetry context.
     */
    public void evaluateAllRules() {
        try {
            Map<String, Object> context = buildSensorContext();
            this.allEvaluationResults = policyService.evaluateAllRules(context);
            long triggeredCount = allEvaluationResults.stream().filter(PolicyEvaluationResult::ruleTriggered).count();
            addMessage(FacesMessage.SEVERITY_INFO, "City-Wide Audit Complete",
                    String.format("Evaluated %d municipal rules: %d triggered, %d normal.",
                            allEvaluationResults.size(), triggeredCount, allEvaluationResults.size() - triggeredCount));
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Batch Audit Error", e.getMessage());
        }
    }

    /**
     * Action: Registers a new DSL policy rule into MySQL.
     */
    public void addNewRule() {
        try {
            PolicyRuleEntity saved = policyService.saveRule(newRuleName, newRuleExpression, newRuleDescription);
            addMessage(FacesMessage.SEVERITY_INFO, "Rule Registered",
                    "Policy rule [" + saved.getRuleName() + "] saved and parsed into AST successfully.");

            // Reset form
            this.newRuleName = "RULE_" + System.currentTimeMillis() % 10000;
            this.newRuleExpression = "";
            this.newRuleDescription = "";
            loadRules();
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Failed to Register Rule", e.getMessage());
        }
    }

    /**
     * Action: Deletes a policy rule from MySQL.
     */
    public void deleteRule(Long id) {
        try {
            boolean deleted = policyService.deleteRule(id);
            if (deleted) {
                addMessage(FacesMessage.SEVERITY_INFO, "Rule Deleted", "Policy rule ID " + id + " removed.");
            } else {
                addMessage(FacesMessage.SEVERITY_WARN, "Not Found", "Policy rule ID " + id + " was not found.");
            }
            loadRules();
        } catch (Exception e) {
            addMessage(FacesMessage.SEVERITY_ERROR, "Delete Failed", e.getMessage());
        }
    }

    public Map<String, Object> buildSensorContext() {
        Map<String, Object> context = new HashMap<>();
        context.put("noise_level", noiseLevel != null ? noiseLevel : 0.0);
        context.put("hour", hour != null ? hour : 0);
        context.put("grid_load", gridLoad != null ? gridLoad : 0.0);
        context.put("ambient_temp", ambientTemp != null ? ambientTemp : 0.0);
        context.put("aqi", aqi != null ? aqi : 0);
        context.put("wind_speed", windSpeed != null ? windSpeed : 0.0);
        context.put("parking_hour", parkingHour != null ? parkingHour : 0);
        context.put("zone_occupancy", zoneOccupancy != null ? zoneOccupancy : 0);
        context.put("speed", speed != null ? speed : 0.0);
        context.put("school_hours", schoolHours != null ? schoolHours : 0);
        return context;
    }

    private void addMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severity, summary, detail));
        }
    }

    // Getters and Setters

    public String getSelectedRuleName() {
        return selectedRuleName;
    }

    public void setSelectedRuleName(String selectedRuleName) {
        this.selectedRuleName = selectedRuleName;
    }

    public String getCustomExpression() {
        return customExpression;
    }

    public void setCustomExpression(String customExpression) {
        this.customExpression = customExpression;
    }

    public Double getNoiseLevel() {
        return noiseLevel;
    }

    public void setNoiseLevel(Double noiseLevel) {
        this.noiseLevel = noiseLevel;
    }

    public Integer getHour() {
        return hour;
    }

    public void setHour(Integer hour) {
        this.hour = hour;
    }

    public Double getGridLoad() {
        return gridLoad;
    }

    public void setGridLoad(Double gridLoad) {
        this.gridLoad = gridLoad;
    }

    public Double getAmbientTemp() {
        return ambientTemp;
    }

    public void setAmbientTemp(Double ambientTemp) {
        this.ambientTemp = ambientTemp;
    }

    public Integer getAqi() {
        return aqi;
    }

    public void setAqi(Integer aqi) {
        this.aqi = aqi;
    }

    public Double getWindSpeed() {
        return windSpeed;
    }

    public void setWindSpeed(Double windSpeed) {
        this.windSpeed = windSpeed;
    }

    public Integer getParkingHour() {
        return parkingHour;
    }

    public void setParkingHour(Integer parkingHour) {
        this.parkingHour = parkingHour;
    }

    public Integer getZoneOccupancy() {
        return zoneOccupancy;
    }

    public void setZoneOccupancy(Integer zoneOccupancy) {
        this.zoneOccupancy = zoneOccupancy;
    }

    public Double getSpeed() {
        return speed;
    }

    public void setSpeed(Double speed) {
        this.speed = speed;
    }

    public Integer getSchoolHours() {
        return schoolHours;
    }

    public void setSchoolHours(Integer schoolHours) {
        this.schoolHours = schoolHours;
    }

    public String getNewRuleName() {
        return newRuleName;
    }

    public void setNewRuleName(String newRuleName) {
        this.newRuleName = newRuleName;
    }

    public String getNewRuleExpression() {
        return newRuleExpression;
    }

    public void setNewRuleExpression(String newRuleExpression) {
        this.newRuleExpression = newRuleExpression;
    }

    public String getNewRuleDescription() {
        return newRuleDescription;
    }

    public void setNewRuleDescription(String newRuleDescription) {
        this.newRuleDescription = newRuleDescription;
    }

    public PolicyEvaluationResult getLastResult() {
        return lastResult;
    }

    public List<PolicyEvaluationResult> getAllEvaluationResults() {
        return allEvaluationResults;
    }

    public List<PolicyRuleEntity> getPolicyRules() {
        return policyRules;
    }
}

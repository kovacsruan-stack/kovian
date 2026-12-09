package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.membership.enums.MembershipType;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commercial_plans", indexes = {
        @Index(name = "idx_commercial_plan_trainer", columnList = "trainer_id"),
        @Index(name = "idx_commercial_plan_active", columnList = "active"),
        @Index(name = "idx_commercial_plan_name", columnList = "name"),
        @Index(name = "idx_commercial_plan_template", columnList = "contract_template_id"),
        @Index(name = "idx_commercial_plan_sales_status", columnList = "sales_status"),
        @Index(name = "idx_commercial_plan_market_region", columnList = "market_region")
})
public class CommercialPlan extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trainer_id", nullable = false)
    private TrainerProfile trainer;
    @Column(nullable = false, length = 120) private String name;
    @Column(columnDefinition = "TEXT") private String description;
    @Enumerated(EnumType.STRING) @Column(name = "membership_type", nullable = false, length = 30) private MembershipType membershipType;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(name = "duration_months") private Integer durationMonths;
    @Column(name = "visit_limit") private Integer visitLimit;
    @Column(name = "sessions_per_week") private Integer sessionsPerWeek;
    @Column(length = 40) private String modality;
    @Column(name = "contract_template_id", length = 36) private String contractTemplateId;
    @Column(name = "replacement_enabled", nullable = false) private boolean replacementEnabled;
    @Column(name = "replacement_credits", nullable = false) private Integer replacementCredits;
    @Column(name = "replacement_validity_days", nullable = false) private Integer replacementValidityDays;
    @Column(name = "cancellation_window_hours", nullable = false) private Integer cancellationWindowHours;
    @Column(name = "sales_status", nullable = false, length = 30) private String salesStatus;
    @Column(name = "market_region", nullable = false, length = 20) private String marketRegion;
    @Column(nullable = false) private boolean active;

    public CommercialPlan() { super(); }
    public CommercialPlan(String name, String description, MembershipType membershipType, BigDecimal price, Integer durationMonths,
                          Integer visitLimit, Integer sessionsPerWeek, String modality, String contractTemplateId,
                          boolean replacementEnabled, Integer replacementCredits, Integer replacementValidityDays,
                          Integer cancellationWindowHours, String salesStatus, String marketRegion, boolean active) {
        super(); this.name=name; this.description=description; this.membershipType=membershipType; this.price=price;
        this.durationMonths=durationMonths; this.visitLimit=visitLimit; this.sessionsPerWeek=sessionsPerWeek; this.modality=modality;
        this.contractTemplateId=contractTemplateId; this.replacementEnabled=replacementEnabled; this.replacementCredits=replacementCredits;
        this.replacementValidityDays=replacementValidityDays; this.cancellationWindowHours=cancellationWindowHours;
        this.salesStatus=salesStatus; this.marketRegion=marketRegion; this.active=active;
    }

    @JsonIgnore
    public TrainerProfile getTrainer(){return trainer;}
    public void setTrainer(TrainerProfile v){trainer=v;}
    @JsonProperty("trainerId")
    public String getTrainerId(){return trainer == null ? null : trainer.getId();}
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public MembershipType getMembershipType(){return membershipType;} public void setMembershipType(MembershipType v){membershipType=v;}
    public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal v){price=v;}
    public Integer getDurationMonths(){return durationMonths;} public void setDurationMonths(Integer v){durationMonths=v;}
    public Integer getVisitLimit(){return visitLimit;} public void setVisitLimit(Integer v){visitLimit=v;}
    public Integer getSessionsPerWeek(){return sessionsPerWeek;} public void setSessionsPerWeek(Integer v){sessionsPerWeek=v;}
    public String getModality(){return modality;} public void setModality(String v){modality=v;}
    public String getContractTemplateId(){return contractTemplateId;} public void setContractTemplateId(String v){contractTemplateId=v;}
    public boolean isReplacementEnabled(){return replacementEnabled;} public void setReplacementEnabled(boolean v){replacementEnabled=v;}
    public Integer getReplacementCredits(){return replacementCredits;} public void setReplacementCredits(Integer v){replacementCredits=v;}
    public Integer getReplacementValidityDays(){return replacementValidityDays;} public void setReplacementValidityDays(Integer v){replacementValidityDays=v;}
    public Integer getCancellationWindowHours(){return cancellationWindowHours;} public void setCancellationWindowHours(Integer v){cancellationWindowHours=v;}
    public String getSalesStatus(){return salesStatus;} public void setSalesStatus(String v){salesStatus=v;}
    public String getMarketRegion(){return marketRegion;} public void setMarketRegion(String v){marketRegion=v;}
    public boolean isActive(){return active;} public void setActive(boolean v){active=v;}

    public static Builder builder(){return new Builder();}
    public static class Builder {
        private String name,description,modality,contractTemplateId,salesStatus,marketRegion; private MembershipType membershipType; private BigDecimal price;
        private Integer durationMonths,visitLimit,sessionsPerWeek,replacementCredits,replacementValidityDays,cancellationWindowHours; private boolean replacementEnabled,active;
        private TrainerProfile trainer;
        private String id,createdBy,lastModifiedBy; private LocalDateTime createdDate,lastModifiedDate;
        public Builder trainer(TrainerProfile v){trainer=v;return this;}
        public Builder name(String v){name=v;return this;} public Builder description(String v){description=v;return this;}
        public Builder membershipType(MembershipType v){membershipType=v;return this;} public Builder price(BigDecimal v){price=v;return this;}
        public Builder durationMonths(Integer v){durationMonths=v;return this;} public Builder visitLimit(Integer v){visitLimit=v;return this;}
        public Builder sessionsPerWeek(Integer v){sessionsPerWeek=v;return this;} public Builder modality(String v){modality=v;return this;}
        public Builder contractTemplateId(String v){contractTemplateId=v;return this;} public Builder replacementEnabled(boolean v){replacementEnabled=v;return this;}
        public Builder replacementCredits(Integer v){replacementCredits=v;return this;} public Builder replacementValidityDays(Integer v){replacementValidityDays=v;return this;}
        public Builder cancellationWindowHours(Integer v){cancellationWindowHours=v;return this;} public Builder salesStatus(String v){salesStatus=v;return this;}
        public Builder marketRegion(String v){marketRegion=v;return this;} public Builder active(boolean v){active=v;return this;}
        public Builder id(String v){id=v;return this;} public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}
        public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public CommercialPlan build(){CommercialPlan r=new CommercialPlan(name,description,membershipType,price,durationMonths,visitLimit,sessionsPerWeek,modality,contractTemplateId,replacementEnabled,replacementCredits,replacementValidityDays,cancellationWindowHours,salesStatus,marketRegion,active); r.setTrainer(trainer); r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}

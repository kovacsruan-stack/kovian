package com.dev.quikkkk.modules.nutrition.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "water_intake", indexes = @Index(name = "idx_water_client_date", columnList = "client_id, intake_date DESC"))
public class WaterIntake extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @Column(name = "intake_date", nullable = false) private LocalDate intakeDate;
    @Column(name = "amount_ml", nullable = false) private Integer amountMl;
    @Column(name = "target_ml") private Integer targetMl;
    @Column(name = "intake_time") private LocalDateTime intakeTime;

    public WaterIntake(){super();}
    public WaterIntake(ClientProfile client, LocalDate intakeDate, Integer amountMl, Integer targetMl, LocalDateTime intakeTime){super();this.client=client;this.intakeDate=intakeDate;this.amountMl=amountMl;this.targetMl=targetMl;this.intakeTime=intakeTime;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;}
    public LocalDate getIntakeDate(){return intakeDate;} public void setIntakeDate(LocalDate v){intakeDate=v;}
    public Integer getAmountMl(){return amountMl;} public void setAmountMl(Integer v){amountMl=v;}
    public Integer getTargetMl(){return targetMl;} public void setTargetMl(Integer v){targetMl=v;}
    public LocalDateTime getIntakeTime(){return intakeTime;} public void setIntakeTime(LocalDateTime v){intakeTime=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private ClientProfile client;private LocalDate intakeDate;private Integer amountMl,targetMl;private LocalDateTime intakeTime;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder client(ClientProfile v){client=v;return this;}public Builder intakeDate(LocalDate v){intakeDate=v;return this;}public Builder amountMl(Integer v){amountMl=v;return this;}public Builder targetMl(Integer v){targetMl=v;return this;}public Builder intakeTime(LocalDateTime v){intakeTime=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public WaterIntake build(){WaterIntake r=new WaterIntake(client,intakeDate,amountMl,targetMl,intakeTime);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}

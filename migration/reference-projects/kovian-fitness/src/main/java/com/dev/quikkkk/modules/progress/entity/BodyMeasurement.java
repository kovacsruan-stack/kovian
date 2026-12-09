package com.dev.quikkkk.modules.progress.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.enums.ClientGender;
import com.dev.quikkkk.modules.progress.enums.MeasurementType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "body_measurements")
public class BodyMeasurement extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @Column(name = "measurement_date", nullable = false) private LocalDateTime measurementDate;
    @Column(name = "weight") private Double weight;
    @Column(name = "body_fat_percentage") private Double bodyFatPercentage;
    @Column(name = "muscle_mass") private Double muscleMass;
    @Column(name = "bmi") private Double bmi;
    @Column(name = "bmr") private Integer bmr;
    @Column(name = "body_water_percentage") private Double bodyWaterPercentage;
    @Column(name = "body_mass") private Double boneMass;
    @Column(name = "visceral_fat_level") private Integer visceralFatLevel;
    @ElementCollection @CollectionTable(name = "body_measurement_details", joinColumns = @JoinColumn(name = "measurement_id")) @MapKeyColumn(name = "measurement_type") @Column(name = "value") private Map<MeasurementType, Double> measurements;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "photo_url") private String photoUrl;
    @OneToMany(mappedBy = "measurement") private Set<ProgressPhoto> progressPhotos;

    public BodyMeasurement(){super();}
    public BodyMeasurement(ClientProfile client, LocalDateTime measurementDate, Double weight, Double bodyFatPercentage, Double muscleMass, Double bmi, Integer bmr, Double bodyWaterPercentage, Double boneMass, Integer visceralFatLevel, Map<MeasurementType,Double> measurements, String notes, String photoUrl, Set<ProgressPhoto> progressPhotos){super();this.client=client;this.measurementDate=measurementDate;this.weight=weight;this.bodyFatPercentage=bodyFatPercentage;this.muscleMass=muscleMass;this.bmi=bmi;this.bmr=bmr;this.bodyWaterPercentage=bodyWaterPercentage;this.boneMass=boneMass;this.visceralFatLevel=visceralFatLevel;this.measurements=measurements;this.notes=notes;this.photoUrl=photoUrl;this.progressPhotos=progressPhotos;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;} public LocalDateTime getMeasurementDate(){return measurementDate;} public void setMeasurementDate(LocalDateTime v){measurementDate=v;}
    public Double getWeight(){return weight;} public void setWeight(Double v){weight=v;} public Double getBodyFatPercentage(){return bodyFatPercentage;} public void setBodyFatPercentage(Double v){bodyFatPercentage=v;}
    public Double getMuscleMass(){return muscleMass;} public void setMuscleMass(Double v){muscleMass=v;} public Double getBmi(){return bmi;} public void setBmi(Double v){bmi=v;}
    public Integer getBmr(){return bmr;} public void setBmr(Integer v){bmr=v;} public Double getBodyWaterPercentage(){return bodyWaterPercentage;} public void setBodyWaterPercentage(Double v){bodyWaterPercentage=v;}
    public Double getBoneMass(){return boneMass;} public void setBoneMass(Double v){boneMass=v;} public Integer getVisceralFatLevel(){return visceralFatLevel;} public void setVisceralFatLevel(Integer v){visceralFatLevel=v;}
    public Map<MeasurementType,Double> getMeasurements(){return measurements;} public void setMeasurements(Map<MeasurementType,Double> v){measurements=v;} public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
    public String getPhotoUrl(){return photoUrl;} public void setPhotoUrl(String v){photoUrl=v;} public Set<ProgressPhoto> getProgressPhotos(){return progressPhotos;} public void setProgressPhotos(Set<ProgressPhoto> v){progressPhotos=v;}
    public void calculateDerivedMetrics(Double heightCm, LocalDate birthDate, ClientGender gender) {
        if (this.bmi == null && this.weight != null && heightCm != null && heightCm > 0) { double h=heightCm/100.0; this.bmi=Math.round((this.weight/(h*h))*100.0)/100.0; }
        if (this.bmr == null && this.weight != null && heightCm != null && birthDate != null && gender != null) { int age=Period.between(birthDate,LocalDate.now()).getYears(); double calc=gender==ClientGender.MALE?(10*this.weight)+(6.25*heightCm)-(5*age)+5:(10*this.weight)+(6.25*heightCm)-(5*age)-161; this.bmr=(int)Math.round(calc); }
    }
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private ClientProfile client;private LocalDateTime measurementDate;private Double weight,bodyFatPercentage,muscleMass,bmi,bodyWaterPercentage,boneMass;private Integer bmr,visceralFatLevel;private Map<MeasurementType,Double> measurements;private String notes,photoUrl;private Set<ProgressPhoto> progressPhotos;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder client(ClientProfile v){client=v;return this;}public Builder measurementDate(LocalDateTime v){measurementDate=v;return this;}public Builder weight(Double v){weight=v;return this;}public Builder bodyFatPercentage(Double v){bodyFatPercentage=v;return this;}public Builder muscleMass(Double v){muscleMass=v;return this;}public Builder bmi(Double v){bmi=v;return this;}public Builder bmr(Integer v){bmr=v;return this;}public Builder bodyWaterPercentage(Double v){bodyWaterPercentage=v;return this;}public Builder boneMass(Double v){boneMass=v;return this;}public Builder visceralFatLevel(Integer v){visceralFatLevel=v;return this;}public Builder measurements(Map<MeasurementType,Double> v){measurements=v;return this;}public Builder notes(String v){notes=v;return this;}public Builder photoUrl(String v){photoUrl=v;return this;}public Builder progressPhotos(Set<ProgressPhoto> v){progressPhotos=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public BodyMeasurement build(){BodyMeasurement r=new BodyMeasurement(client,measurementDate,weight,bodyFatPercentage,muscleMass,bmi,bmr,bodyWaterPercentage,boneMass,visceralFatLevel,measurements,notes,photoUrl,progressPhotos);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}

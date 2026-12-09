package com.dev.quikkkk.modules.membership.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "financial_settings", indexes = {
        @Index(name = "uk_financial_settings_trainer", columnList = "trainer_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FinancialSettings extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trainer_id", nullable = false, unique = true)
    private TrainerProfile trainer;
    @Column(name = "pix_key", length = 255) private String pixKey;
    @Column(name = "pix_holder_name", length = 160) private String pixHolderName;
    @Column(name = "bank_name", length = 160) private String bankName;
    @Column(name = "bank_holder_name", length = 160) private String bankHolderName;
    @Column(name = "iban", length = 80) private String iban;
    @Column(name = "bic_swift", length = 40) private String bicSwift;
    @Column(name = "bank_instructions", length = 1000) private String bankInstructions;
    @Column(name = "default_currency", length = 3, nullable = false) private String defaultCurrency;

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private TrainerProfile trainer;
        private String pixKey;
        private String pixHolderName;
        private String bankName;
        private String bankHolderName;
        private String iban;
        private String bicSwift;
        private String bankInstructions;
        private String defaultCurrency;
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;

        public Builder trainer(TrainerProfile value) { this.trainer = value; return this; }
        public Builder pixKey(String value) { this.pixKey = value; return this; }
        public Builder pixHolderName(String value) { this.pixHolderName = value; return this; }
        public Builder bankName(String value) { this.bankName = value; return this; }
        public Builder bankHolderName(String value) { this.bankHolderName = value; return this; }
        public Builder iban(String value) { this.iban = value; return this; }
        public Builder bicSwift(String value) { this.bicSwift = value; return this; }
        public Builder bankInstructions(String value) { this.bankInstructions = value; return this; }
        public Builder defaultCurrency(String value) { this.defaultCurrency = value; return this; }
        public Builder id(String value) { this.id = value; return this; }
        public Builder createdDate(LocalDateTime value) { this.createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { this.lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { this.createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { this.lastModifiedBy = value; return this; }

        public FinancialSettings build() {
            FinancialSettings entity = new FinancialSettings();
            entity.setId(id);
            entity.setCreatedDate(createdDate);
            entity.setLastModifiedDate(lastModifiedDate);
            entity.setCreatedBy(createdBy);
            entity.setLastModifiedBy(lastModifiedBy);
            entity.trainer = trainer;
            entity.pixKey = pixKey;
            entity.pixHolderName = pixHolderName;
            entity.bankName = bankName;
            entity.bankHolderName = bankHolderName;
            entity.iban = iban;
            entity.bicSwift = bicSwift;
            entity.bankInstructions = bankInstructions;
            entity.defaultCurrency = defaultCurrency;
            return entity;
        }
    }
}

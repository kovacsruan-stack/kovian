package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "contract_templates", indexes = {
        @Index(name = "idx_contract_template_active", columnList = "active"),
        @Index(name = "idx_contract_template_name", columnList = "name")
})
public class ContractTemplate extends BaseEntity {
    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, length = 40)
    private String version;

    @Column(nullable = false)
    private boolean active;

    public ContractTemplate() {
        super();
    }

    public ContractTemplate(String name, String content, String version, boolean active) {
        super();
        this.name = name;
        this.content = content;
        this.version = version;
        this.active = active;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String name;
        private String content;
        private String version;
        private boolean active;
        private String id;
        private java.time.LocalDateTime createdDate;
        private java.time.LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;

        public Builder name(String value) { name = value; return this; }
        public Builder content(String value) { content = value; return this; }
        public Builder version(String value) { version = value; return this; }
        public Builder active(boolean value) { active = value; return this; }
        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(java.time.LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(java.time.LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }

        public ContractTemplate build() {
            ContractTemplate result = new ContractTemplate(name, content, version, active);
            result.setId(id);
            result.setCreatedDate(createdDate);
            result.setLastModifiedDate(lastModifiedDate);
            result.setCreatedBy(createdBy);
            result.setLastModifiedBy(lastModifiedBy);
            return result;
        }
    }
}

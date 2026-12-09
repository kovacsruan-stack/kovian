package com.dev.quikkkk.modules.user.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "roles")
public class Role extends BaseEntity {
    @Column(name = "role_name", nullable = false, unique = true)
    private String name;

    public Role() {
        super();
    }

    public Role(String name) {
        super();
        this.name = name;
    }

    public Role(String id, LocalDateTime createdDate, LocalDateTime lastModifiedDate,
                String createdBy, String lastModifiedBy, String name) {
        super(id, createdDate, lastModifiedDate, createdBy, lastModifiedBy);
        this.name = name;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;
        private String name;

        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }
        public Builder name(String value) { name = value; return this; }

        public Role build() {
            return new Role(id, createdDate, lastModifiedDate, createdBy, lastModifiedBy, name);
        }
    }
}

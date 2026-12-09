package com.dev.quikkkk.modules.user.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_groups", indexes = {
        @Index(name = "idx_student_group_active", columnList = "active"),
        @Index(name = "idx_student_group_name", columnList = "name")
})
public class StudentGroup extends BaseEntity {
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean active;

    public StudentGroup() { super(); }
    public StudentGroup(String name, String description, boolean active) { super(); this.name = name; this.description = description; this.active = active; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String id, name, description, createdBy, lastModifiedBy; private boolean active; private LocalDateTime createdDate, lastModifiedDate;
        public Builder id(String v){id=v;return this;} public Builder name(String v){name=v;return this;} public Builder description(String v){description=v;return this;}
        public Builder active(boolean v){active=v;return this;} public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}
        public StudentGroup build(){StudentGroup r=new StudentGroup(name,description,active);r.setId(id);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);return r;}
    }
}

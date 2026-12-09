package com.dev.quikkkk.modules.commercial.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import jakarta.persistence.*;

@Entity @Table(name="sales_pages",indexes=@Index(name="idx_sales_page_trainer_published",columnList="trainer_id,published"))
public class SalesPage extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="trainer_id",nullable=false) private TrainerProfile trainer;
 @Column(nullable=false,unique=true,length=160) private String slug;
 @Column(nullable=false,length=180) private String title;
 @Column(length=500) private String subtitle;
 @Column(columnDefinition="TEXT") private String description;
 @Column(nullable=false) private boolean published;
 @Column(length=500) private String contactUrl;
 public SalesPage(){super();}
 public TrainerProfile getTrainer(){return trainer;} public void setTrainer(TrainerProfile v){trainer=v;} public String getSlug(){return slug;} public void setSlug(String v){slug=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getSubtitle(){return subtitle;} public void setSubtitle(String v){subtitle=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;} public boolean isPublished(){return published;} public void setPublished(boolean v){published=v;} public String getContactUrl(){return contactUrl;} public void setContactUrl(String v){contactUrl=v;}
}

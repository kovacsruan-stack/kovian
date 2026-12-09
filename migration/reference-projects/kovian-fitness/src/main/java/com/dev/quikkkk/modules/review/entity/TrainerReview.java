package com.dev.quikkkk.modules.review.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(name = "trainer_reviews", indexes = {
        @Index(name = "idx_review_trainer", columnList = "trainer_id"),
        @Index(name = "idx_review_client", columnList = "client_id"),
        @Index(name = "idx_review_rating", columnList = "rating"),
        @Index(name = "idx_review_created", columnList = "created_date DESC")
}, uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "trainer_id"}))
public class TrainerReview extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile reviewer;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "trainer_id", nullable = false) private TrainerProfile trainer;
    @Column(name = "rating", nullable = false) private Integer rating;
    @Column(name = "comment", columnDefinition = "TEXT") private String comment;
    @Column(name = "professionalism_rating") private Integer professionalismRating;
    @Column(name = "knowledge_rating") private Integer knowledgeRating;
    @Column(name = "communication_rating") private Integer communicationRating;
    @Column(name = "motivation_rating") private Integer motivationRating;
    @Column(name = "visible", nullable = false) private boolean visible;
    @Column(name = "moderated_by_admin_id") private String moderatedByAdminId;
    @Column(name = "moderated_at") private LocalDateTime moderatedAt;
    @Column(name = "hidden_reason", length = 500) private String hiddenReason;
    @Column(name = "edited", nullable = false) private boolean edited;
    @Column(name = "edited_at") private LocalDateTime editedAt;

    public TrainerReview(){super();}
    public TrainerReview(ClientProfile reviewer, TrainerProfile trainer, Integer rating, String comment, Integer professionalismRating, Integer knowledgeRating, Integer communicationRating, Integer motivationRating, boolean visible, String moderatedByAdminId, LocalDateTime moderatedAt, String hiddenReason, boolean edited, LocalDateTime editedAt){super();this.reviewer=reviewer;this.trainer=trainer;this.rating=rating;this.comment=comment;this.professionalismRating=professionalismRating;this.knowledgeRating=knowledgeRating;this.communicationRating=communicationRating;this.motivationRating=motivationRating;this.visible=visible;this.moderatedByAdminId=moderatedByAdminId;this.moderatedAt=moderatedAt;this.hiddenReason=hiddenReason;this.edited=edited;this.editedAt=editedAt;}
    public ClientProfile getReviewer(){return reviewer;} public void setReviewer(ClientProfile v){reviewer=v;}
    public TrainerProfile getTrainer(){return trainer;} public void setTrainer(TrainerProfile v){trainer=v;}
    public Integer getRating(){return rating;} public void setRating(Integer v){rating=v;}
    public String getComment(){return comment;} public void setComment(String v){comment=v;}
    public Integer getProfessionalismRating(){return professionalismRating;} public void setProfessionalismRating(Integer v){professionalismRating=v;}
    public Integer getKnowledgeRating(){return knowledgeRating;} public void setKnowledgeRating(Integer v){knowledgeRating=v;}
    public Integer getCommunicationRating(){return communicationRating;} public void setCommunicationRating(Integer v){communicationRating=v;}
    public Integer getMotivationRating(){return motivationRating;} public void setMotivationRating(Integer v){motivationRating=v;}
    public boolean isVisible(){return visible;} public void setVisible(boolean v){visible=v;}
    public String getModeratedByAdminId(){return moderatedByAdminId;} public void setModeratedByAdminId(String v){moderatedByAdminId=v;}
    public LocalDateTime getModeratedAt(){return moderatedAt;} public void setModeratedAt(LocalDateTime v){moderatedAt=v;}
    public String getHiddenReason(){return hiddenReason;} public void setHiddenReason(String v){hiddenReason=v;}
    public boolean isEdited(){return edited;} public void setEdited(boolean v){edited=v;}
    public LocalDateTime getEditedAt(){return editedAt;} public void setEditedAt(LocalDateTime v){editedAt=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private ClientProfile reviewer;private TrainerProfile trainer;private Integer rating,professionalismRating,knowledgeRating,communicationRating,motivationRating;private String comment;private boolean visible;private String moderatedByAdminId;private LocalDateTime moderatedAt;private String hiddenReason;private boolean edited;private LocalDateTime editedAt;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder reviewer(ClientProfile v){reviewer=v;return this;}public Builder trainer(TrainerProfile v){trainer=v;return this;}public Builder rating(Integer v){rating=v;return this;}public Builder comment(String v){comment=v;return this;}public Builder professionalismRating(Integer v){professionalismRating=v;return this;}public Builder knowledgeRating(Integer v){knowledgeRating=v;return this;}public Builder communicationRating(Integer v){communicationRating=v;return this;}public Builder motivationRating(Integer v){motivationRating=v;return this;}public Builder visible(boolean v){visible=v;return this;}public Builder moderatedByAdminId(String v){moderatedByAdminId=v;return this;}public Builder moderatedAt(LocalDateTime v){moderatedAt=v;return this;}public Builder hiddenReason(String v){hiddenReason=v;return this;}public Builder edited(boolean v){edited=v;return this;}public Builder editedAt(LocalDateTime v){editedAt=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public TrainerReview build(){TrainerReview r=new TrainerReview(reviewer,trainer,rating,comment,professionalismRating,knowledgeRating,communicationRating,motivationRating,visible,moderatedByAdminId,moderatedAt,hiddenReason,edited,editedAt);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}

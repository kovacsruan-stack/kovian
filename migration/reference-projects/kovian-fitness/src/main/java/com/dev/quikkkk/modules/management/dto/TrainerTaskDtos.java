package com.dev.quikkkk.modules.management.dto;
import com.dev.quikkkk.modules.management.enums.TrainerTaskPriority;
import com.dev.quikkkk.modules.management.enums.TrainerTaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class TrainerTaskDtos {
 private TrainerTaskDtos(){}
 public record CreateRequest(@NotBlank @Size(max=180) String title,@Size(max=5000) String description,String clientId,TrainerTaskPriority priority,LocalDateTime dueAt){}
 public record StatusRequest(TrainerTaskStatus status){}
 public record SnoozeRequest(LocalDateTime until){}
 public record Response(String id,String clientId,String clientName,String title,String description,TrainerTaskPriority priority,TrainerTaskStatus status,String sourceType,String dueAt,String snoozedUntil,String completedAt){}
}
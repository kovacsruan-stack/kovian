package com.dev.quikkkk.modules.workout.dto.response;
import lombok.Builder;
import lombok.Getter;
@Getter @Builder
public class ExerciseMediaResponse {
 private String id;
 private String mediaType;
 private String title;
 private int sortOrder;
 private boolean primary;
 private String url;
}

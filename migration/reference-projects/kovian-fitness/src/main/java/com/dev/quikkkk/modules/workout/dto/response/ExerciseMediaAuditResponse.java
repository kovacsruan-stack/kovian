package com.dev.quikkkk.modules.workout.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseMediaAuditResponse {
    private long total;
    private long withVideo;
    private long withImage;
    private long withAnyMedia;
    private long withoutMedia;
    private long withLicensedSource;
    private long withExternalSource;
    private long duplicateNames;
    private List<SourceCount> bySource;

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SourceCount {
        private String source;
        private long total;
        private long withVideo;
        private long withImage;
    }
}

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
class ExerciseMediaSourceCount {
    private String source;
    private long total;
    private long withVideo;
    private long withImage;
}
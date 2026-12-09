package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseMediaAuditResponse;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.service.ExerciseMediaAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExerciseMediaAuditServiceImpl implements ExerciseMediaAuditService {
    private final IExerciseRepository repository;

    @Override
    @Transactional(readOnly = true)
    public ExerciseMediaAuditResponse audit() {
        long total = repository.count();
        long withVideo = repository.countByVideoUrlIsNotNullAndVideoUrlNot("");
        long withImage = repository.countByImageUrlIsNotNullAndImageUrlNot("");
        long withAnyMedia = repository.countWithAnyMedia();
        long withoutMedia = total - withAnyMedia;
        long licensed = repository.countBySourceLicenseIsNotNullAndSourceLicenseNot("");
        long external = repository.countByExternalSourceIsNotNullAndExternalSourceNot("");
        long duplicateNames = repository.countDuplicateActiveNames();
        List<ExerciseMediaAuditResponse.SourceCount> bySource = repository.countMediaBySource().stream().map(row -> ExerciseMediaAuditResponse.SourceCount.builder()
                .source(String.valueOf(row[0])).total(((Number) row[1]).longValue()).withVideo(((Number) row[2]).longValue()).withImage(((Number) row[3]).longValue()).build()).collect(Collectors.toList());

        return ExerciseMediaAuditResponse.builder()
                .total(total)
                .withVideo(withVideo)
                .withImage(withImage)
                .withAnyMedia(withAnyMedia)
                .withoutMedia(withoutMedia)
                .withLicensedSource(licensed)
                .withExternalSource(external)
                .duplicateNames(duplicateNames)
                .bySource(bySource)
                .build();
    }
}
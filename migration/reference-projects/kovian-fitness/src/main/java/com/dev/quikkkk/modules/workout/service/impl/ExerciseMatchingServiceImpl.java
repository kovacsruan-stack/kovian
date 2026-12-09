package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseMatchResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import com.dev.quikkkk.modules.workout.mapper.ExerciseMapper;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.service.ExerciseMatchingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ExerciseMatchingServiceImpl implements ExerciseMatchingService {
    private final IExerciseRepository repository;
    private final ExerciseMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<ExerciseMatchResponse> findMatches(String name, String muscle, String equipment, int limit) {
        String target = normalize(name);
        MuscleGroup targetMuscle = parseMuscle(muscle);
        String targetEquipment = normalize(equipment);
        return repository.findAllByActiveTrue(org.springframework.data.domain.Sort.by("name")).stream()
                .map(exercise -> score(exercise, target, targetMuscle, targetEquipment))
                .filter(result -> result.getScore() >= 35)
                .sorted(Comparator.comparingInt(ExerciseMatchResponse::getScore).reversed()
                        .thenComparing(r -> r.getExercise().getName(), String.CASE_INSENSITIVE_ORDER))
                .limit(limit)
                .toList();
    }

    private ExerciseMatchResponse score(Exercise e, String target, MuscleGroup muscle, String equipment) {
        String exerciseName = normalize(e.getName());
        int score = 0;
        if (exerciseName.equals(target)) score += 70;
        else if (exerciseName.contains(target) || target.contains(exerciseName)) score += 55;
        else {
            String[] tokens = target.split(" ");
            long common = java.util.Arrays.stream(tokens).filter(t -> t.length() >= 3 && exerciseName.contains(t)).count();
            score += (int) Math.min(45, common * 15);
        }
        if (muscle != null && (e.getPrimaryMuscleGroup() == muscle || e.getSecondaryMuscleGroups().contains(muscle))) score += 25;
        if (equipment != null && normalize(e.getEquipment()).contains(equipment)) score += 20;
        String reason = score >= 90 ? "Nome, mÃºsculo e equipamento compatÃ­veis" :
                score >= 70 ? "Nome e caracterÃ­sticas compatÃ­veis" : "Nome parcialmente compatÃ­vel";
        return ExerciseMatchResponse.builder().exercise(mapper.toResponse(e)).score(Math.min(score, 100)).reason(reason).build();
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT).trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static MuscleGroup parseMuscle(String value) {
        if (value == null || value.isBlank()) return null;
        try { return MuscleGroup.valueOf(value.trim().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException ignored) { return null; }
    }
}

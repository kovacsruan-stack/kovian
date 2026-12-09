package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseCatalogImportResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.service.ExerciseCatalogImportService;
import com.dev.quikkkk.modules.workout.service.ExercisePtBrLocalizationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExerciseCatalogImportServiceImpl implements ExerciseCatalogImportService {
    private static final String SOURCE = "yuhonas/free-exercise-db";
    private static final String LICENSE = "Unlicense/Public Domain";
    private static final String JSON_URL = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json";
    private static final String IMAGE_BASE = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/";
    private final IExerciseRepository exerciseRepository;
    private final ObjectMapper objectMapper;
    private final ExercisePtBrLocalizationService localizationService;

    @Override
    @Transactional
    @CacheEvict(value = {"lists", "exercises"}, allEntries = true)
    public ExerciseCatalogImportResponse importPublicCatalog() {
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(JSON_URL))
                    .timeout(Duration.ofSeconds(60))
                    .header("Accept", "application/json")
                    .GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Fonte retornou HTTP " + response.statusCode());
            }

            List<JsonNode> items = objectMapper.readValue(response.body(), new TypeReference<>() {});
            int imported = 0, updated = 0, skipped = 0, rejected = 0;

            for (JsonNode item : items) {
                String externalId = text(item, "id");
                String name = text(item, "name");
                if (externalId == null || name == null || name.isBlank()) {
                    rejected++;
                    continue;
                }

                Exercise exercise = exerciseRepository.findByExternalSourceAndExternalId(SOURCE, externalId).orElse(null);
                if (exercise == null) {
                    exercise = exerciseRepository.findByNameWithoutExternalSource(name).orElse(null);
                    if (exercise != null && exercise.getExternalSource() != null && !SOURCE.equals(exercise.getExternalSource())) {
                        skipped++;
                        continue;
                    }
                }

                boolean isNew = exercise == null;
                if (isNew) {
                    exercise = new Exercise();
                    exercise.setCreatedBy("SYSTEM_IMPORT");
                    exercise.setActive(true);
                } else if (!SOURCE.equals(exercise.getExternalSource()) && exercise.getVideoUrl() != null && !exercise.getVideoUrl().isBlank()) {
                    skipped++;
                    continue;
                }

                exercise.setOriginalName(name.trim());
                var localized = localizationService.localize(name.trim(), buildDescription(item), joinInstructions(item), text(item, "equipment"), text(item, "level"));
                exercise.setName(localized.name());
                exercise.setDescription(localized.description());
                exercise.setCategory(mapCategory(text(item, "category")));
                exercise.setPrimaryMuscleGroup(mapMuscle(first(item, "primaryMuscles", "primaryMuscle")));
                exercise.setSecondaryMuscleGroups(mapSecondary(item));
                exercise.setInstructions(localized.instructions());
                exercise.setEquipment(localized.equipment());
                exercise.setDifficulty(localized.difficulty());
                exercise.setExternalSource(SOURCE);
                exercise.setExternalId(externalId);
                exercise.setSourceLicense(LICENSE);
                exercise.setMediaType("IMAGE_SEQUENCE");
                exercise.setMediaAttribution("Public Domain / Unlicense — source: yuhonas/free-exercise-db");

                JsonNode images = item.get("images");
                if (images != null && images.isArray() && images.size() > 0) {
                    String relative = images.get(0).asText();
                    exercise.setImageUrl(IMAGE_BASE + relative);
                }

                exerciseRepository.save(exercise);
                if (isNew) imported++; else updated++;
            }

            return ExerciseCatalogImportResponse.builder()
                    .source(SOURCE).discovered(items.size()).imported(imported).updated(updated)
                    .skipped(skipped).rejected(rejected)
                    .message("Catálogo público processado de forma idempotente; nenhuma mídia com licença restritiva foi copiada.")
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Importação interrompida", e);
        } catch (Exception e) {
            log.error("Falha ao importar catálogo {}", SOURCE, e);
            throw new IllegalStateException("Não foi possível importar o catálogo público de exercícios", e);
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private String first(JsonNode node, String arrayField, String scalarField) {
        JsonNode array = node.get(arrayField);
        if (array != null && array.isArray() && !array.isEmpty()) return array.get(0).asText();
        return text(node, scalarField);
    }

    private String buildDescription(JsonNode node) {
        String name = text(node, "name");
        String category = text(node, "category");
        return name + (category == null ? "" : " — " + category);
    }

    private String joinInstructions(JsonNode node) {
        JsonNode instructions = node.get("instructions");
        if (instructions == null || !instructions.isArray()) return null;
        StringBuilder result = new StringBuilder();
        for (JsonNode step : instructions) {
            if (step.isTextual() && !step.asText().isBlank()) {
                if (result.length() > 0) result.append("\n");
                result.append(step.asText().trim());
            }
        }
        return result.length() == 0 ? null : result.toString();
    }

    private Set<MuscleGroup> mapSecondary(JsonNode node) {
        Set<MuscleGroup> result = new HashSet<>();
        JsonNode values = node.get("secondaryMuscles");
        if (values != null && values.isArray()) {
            for (JsonNode value : values) result.add(mapMuscle(value.asText()));
        }
        result.remove(mapMuscle(first(node, "primaryMuscles", "primaryMuscle")));
        return result;
    }

    private ExerciseCategory mapCategory(String value) {
        if (value == null) return ExerciseCategory.STRENGTH;
        String v = normalize(value);
        if (v.contains("cardio")) return ExerciseCategory.CARDIO;
        if (v.contains("stretch")) return ExerciseCategory.STRETCHING;
        if (v.contains("yoga")) return ExerciseCategory.YOGA;
        if (v.contains("pilates")) return ExerciseCategory.PILATES;
        if (v.contains("plyometric")) return ExerciseCategory.PLYOMETRIC;
        if (v.contains("olympic")) return ExerciseCategory.OLYMPIC_LIFTING;
        if (v.contains("powerlifting")) return ExerciseCategory.POWERLIFTING;
        if (v.contains("calisthen")) return ExerciseCategory.CALISTHENICS;
        return ExerciseCategory.STRENGTH;
    }

    private MuscleGroup mapMuscle(String value) {
        if (value == null) return MuscleGroup.FULL_BODY;
        String v = normalize(value);
        if (v.contains("chest") || v.contains("pectoral")) return MuscleGroup.CHEST;
        if (v.contains("lat") || v.equals("back") || v.contains("trapez")) return MuscleGroup.BACK;
        if (v.contains("shoulder") || v.contains("deltoid")) return MuscleGroup.SHOULDERS;
        if (v.contains("bicep")) return MuscleGroup.BICEPS;
        if (v.contains("tricep")) return MuscleGroup.TRICEPS;
        if (v.contains("forearm")) return MuscleGroup.FOREARMS;
        if (v.contains("oblique")) return MuscleGroup.OBLIQUES;
        if (v.contains("ab") || v.contains("core") || v.contains("waist")) return MuscleGroup.ABS;
        if (v.contains("lower back") || v.contains("erector")) return MuscleGroup.LOWER_BACK;
        if (v.contains("quad")) return MuscleGroup.QUADS;
        if (v.contains("hamstring")) return MuscleGroup.HAMSTRINGS;
        if (v.contains("glute")) return MuscleGroup.GLUTES;
        if (v.contains("calf") || v.contains("gastrocnemius")) return MuscleGroup.CALVES;
        return MuscleGroup.FULL_BODY;
    }


    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }
}
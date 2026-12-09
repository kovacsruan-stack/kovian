package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.service.ExercisePtBrLocalizationService;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class ExercisePtBrLocalizationServiceImpl implements ExercisePtBrLocalizationService {
    private static final Map<String, String> EXACT_NAMES = Map.ofEntries(
        Map.entry("barbell bench press", "Supino reto com barra"),
        Map.entry("incline dumbbell press", "Supino inclinado com halteres"),
        Map.entry("decline barbell bench press", "Supino declinado com barra"),
        Map.entry("dumbbell bench press", "Supino reto com halteres"),
        Map.entry("barbell back squat", "Agachamento livre com barra"),
        Map.entry("front barbell squat", "Agachamento frontal com barra"),
        Map.entry("romanian deadlift", "Levantamento terra romeno"),
        Map.entry("conventional deadlift", "Levantamento terra convencional"),
        Map.entry("barbell deadlift", "Levantamento terra com barra"),
        Map.entry("lat pulldown", "Puxada frontal na polia"),
        Map.entry("pull up", "Barra fixa"),
        Map.entry("chin up", "Barra fixa com pegada supinada"),
        Map.entry("cable triceps pushdown", "Tríceps na polia"),
        Map.entry("triceps pushdown", "Tríceps na polia"),
        Map.entry("dumbbell biceps curl", "Rosca direta com halteres"),
        Map.entry("barbell curl", "Rosca direta com barra"),
        Map.entry("dumbbell lateral raise", "Elevação lateral com halteres"),
        Map.entry("barbell shoulder press", "Desenvolvimento com barra"),
        Map.entry("dumbbell shoulder press", "Desenvolvimento com halteres"),
        Map.entry("leg press", "Leg press"),
        Map.entry("leg extension", "Cadeira extensora"),
        Map.entry("leg curl", "Mesa flexora"),
        Map.entry("lying leg curl", "Mesa flexora"),
        Map.entry("seated leg curl", "Cadeira flexora"),
        Map.entry("standing calf raise", "Elevação de panturrilhas em pé"),
        Map.entry("seated calf raise", "Elevação de panturrilhas sentado"),
        Map.entry("hip thrust", "Elevação pélvica"),
        Map.entry("glute bridge", "Ponte de glúteos"),
        Map.entry("cable crossover", "Crossover na polia"),
        Map.entry("dumbbell fly", "Crucifixo com halteres"),
        Map.entry("cable fly", "Crucifixo na polia"),
        Map.entry("barbell row", "Remada curvada com barra"),
        Map.entry("seated cable row", "Remada baixa na polia"),
        Map.entry("one arm dumbbell row", "Remada unilateral com halter"),
        Map.entry("walking lunge", "Avanço caminhando"),
        Map.entry("barbell lunge", "Avanço com barra"),
        Map.entry("bulgarian split squat", "Agachamento búlgaro"),
        Map.entry("dumbbell step up", "Subida no banco com halteres"),
        Map.entry("plank", "Prancha"),
        Map.entry("side plank", "Prancha lateral"),
        Map.entry("crunch", "Abdominal curto"),
        Map.entry("bicycle crunch", "Abdominal bicicleta"),
        Map.entry("russian twist", "Rotação de tronco sentado"),
        Map.entry("burpee", "Burpee"),
        Map.entry("mountain climbers", "Escalador"),
        Map.entry("jumping jack", "Polichinelo")
    );

    private static final Map<String, String> EQUIPMENT = Map.ofEntries(
        Map.entry("barbell", "Barra"),
        Map.entry("dumbbell", "Halteres"),
        Map.entry("cable", "Polia"),
        Map.entry("machine", "Máquina"),
        Map.entry("smith machine", "Máquina Smith"),
        Map.entry("ez bar", "Barra W"),
        Map.entry("kettlebell", "Kettlebell"),
        Map.entry("resistance band", "Faixa elástica"),
        Map.entry("band", "Faixa elástica"),
        Map.entry("body only", "Peso corporal"),
        Map.entry("bodyweight", "Peso corporal"),
        Map.entry("bench", "Banco"),
        Map.entry("foam roll", "Rolo de liberação")
    );

    private static final Map<String, String> TERMS = new LinkedHashMap<>();
    static {
        TERMS.put("starting position", "Posição inicial");
        TERMS.put("start position", "Posição inicial");
        TERMS.put("starting position", "Posição inicial");
        TERMS.put("stand with", "Fique em pé com");
        TERMS.put("sit on", "Sente-se no");
        TERMS.put("lie on", "Deite-se no");
        TERMS.put("lie down", "Deite-se");
        TERMS.put("grasp", "Segure");
        TERMS.put("grip", "Segure");
        TERMS.put("hold", "Mantenha");
        TERMS.put("keep your back straight", "Mantenha a coluna alinhada");
        TERMS.put("keep your back", "Mantenha a coluna");
        TERMS.put("lower the", "Desça o");
        TERMS.put("raise the", "Eleve o");
        TERMS.put("lift the", "Eleve o");
        TERMS.put("return to the starting position", "Retorne à posição inicial");
        TERMS.put("return to starting position", "Retorne à posição inicial");
        TERMS.put("repeat", "Repita");
        TERMS.put("slowly", "de forma controlada");
        TERMS.put("breathe out", "Expire");
        TERMS.put("breathe in", "Inspire");
        TERMS.put("inhale", "Inspire");
        TERMS.put("exhale", "Expire");
        TERMS.put("feet shoulder width apart", "pés na largura dos ombros");
        TERMS.put("shoulder width", "largura dos ombros");
        TERMS.put("knees", "joelhos");
        TERMS.put("elbows", "cotovelos");
        TERMS.put("chest", "peito");
        TERMS.put("hips", "quadril");
        TERMS.put("shoulders", "ombros");
        TERMS.put("back", "costas");
        TERMS.put("floor", "chão");
    }

    @Override
    public LocalizedExercise localize(String originalName, String originalDescription, String originalInstructions, String equipment, String difficulty) {
        String name = localizeName(originalName);
        String translatedEquipment = localizeEquipment(equipment);
        String translatedDifficulty = localizeDifficulty(difficulty);
        String description = "Exercício de " + categoryDescription(name) + (translatedEquipment == null ? "." : ", utilizando " + translatedEquipment.toLowerCase(Locale.ROOT) + ".");
        String instructions = translateInstructions(originalInstructions);
        return new LocalizedExercise(name, description, instructions, translatedEquipment, translatedDifficulty);
    }

    @Override
    public void localize(Exercise exercise) {
        LocalizedExercise localized = localize(
            exercise.getOriginalName() == null ? exercise.getName() : exercise.getOriginalName(),
            exercise.getDescription(),
            exercise.getInstructions(),
            exercise.getEquipment(),
            exercise.getDifficulty()
        );
        exercise.setName(localized.name());
        exercise.setDescription(localized.description());
        exercise.setInstructions(localized.instructions());
        exercise.setEquipment(localized.equipment());
        exercise.setDifficulty(localized.difficulty());
    }

    private String localizeName(String original) {
        if (original == null || original.isBlank()) return original;
        String key = normalize(original);
        String exact = EXACT_NAMES.get(key);
        if (exact != null) return exact;
        String result = original.trim();
        result = result.replaceAll("(?i)\\bbarbell\\b", "com barra")
            .replaceAll("(?i)\\bdumbbells?\\b", "com halteres")
            .replaceAll("(?i)\\bcable\\b", "na polia")
            .replaceAll("(?i)\\bmachine\\b", "na máquina")
            .replaceAll("(?i)\\bbench press\\b", "supino")
            .replaceAll("(?i)\\bshoulder press\\b", "desenvolvimento")
            .replaceAll("(?i)\\brow\\b", "remada")
            .replaceAll("(?i)\\bcurl\\b", "rosca")
            .replaceAll("(?i)\\braise\\b", "elevação")
            .replaceAll("(?i)\\bsquat\\b", "agachamento")
            .replaceAll("(?i)\\blunge\\b", "avanço")
            .replaceAll("(?i)\\bdeadlift\\b", "levantamento terra");
        return capitalize(result.replaceAll("\\s+", " ").trim());
    }

    private String translateInstructions(String source) {
        if (source == null || source.isBlank()) return null;
        String result = source.trim();
        for (Map.Entry<String, String> entry : TERMS.entrySet()) {
            result = result.replaceAll("(?i)\\b" + java.util.regex.Pattern.quote(entry.getKey()) + "\\b", entry.getValue());
        }
        return result;
    }

    private String localizeEquipment(String source) {
        if (source == null || source.isBlank()) return source;
        String key = normalize(source);
        if (EQUIPMENT.containsKey(key)) return EQUIPMENT.get(key);
        String result = source;
        for (Map.Entry<String, String> entry : EQUIPMENT.entrySet()) {
            result = result.replaceAll("(?i)\\b" + java.util.regex.Pattern.quote(entry.getKey()) + "\\b", entry.getValue());
        }
        return capitalize(result);
    }

    private String localizeDifficulty(String source) {
        if (source == null || source.isBlank()) return source;
        return switch (normalize(source)) {
            case "beginner", "novice" -> "Iniciante";
            case "intermediate" -> "Intermediário";
            case "advanced" -> "Avançado";
            case "expert" -> "Expert";
            default -> capitalize(source.trim());
        };
    }

    private String categoryDescription(String name) {
        String key = normalize(name);
        if (key.contains("supino") || key.contains("crucifixo")) return "peitoral";
        if (key.contains("remada") || key.contains("puxada") || key.contains("barra fixa")) return "costas";
        if (key.contains("agachamento") || key.contains("leg press") || key.contains("extensora") || key.contains("flexora")) return "membros inferiores";
        if (key.contains("rosca") || key.contains("triceps")) return "membros superiores";
        if (key.contains("panturrilha")) return "panturrilhas";
        if (key.contains("prancha") || key.contains("abdominal")) return "core";
        return "treinamento físico";
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private String capitalize(String value) {
        if (value == null || value.isBlank()) return value;
        return value.substring(0, 1).toUpperCase(Locale.ROOT) + value.substring(1);
    }
}
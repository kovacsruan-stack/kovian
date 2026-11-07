package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Descriptive completeness only; it never infers a health condition or fills a missing field. */
public record ProfileCompleteness(
    int total, int present, int missing, int notAssessed, int notApplicable,
    Integer percentage, List<ProfileField> fields
) {
    public ProfileCompleteness {
        fields = List.copyOf(Objects.requireNonNull(fields, "fields are required"));
    }

    public static ProfileCompleteness assess(List<ProfileField> input) {
        List<ProfileField> fields = List.copyOf(Objects.requireNonNull(input, "fields are required"));
        Set<String> keys = new HashSet<>();
        int present = 0, missing = 0, notAssessed = 0, notApplicable = 0;
        for (ProfileField field : fields) {
            Objects.requireNonNull(field, "profile field must not be null");
            if (!keys.add(field.key().trim().toLowerCase(Locale.forLanguageTag("pt-BR")))) {
                throw new IllegalArgumentException("Duplicate profile field: " + field.key());
            }
            switch (field.status()) {
                case PRESENT -> present++;
                case MISSING -> missing++;
                case NOT_ASSESSED -> notAssessed++;
                case NOT_APPLICABLE -> notApplicable++;
            }
        }
        int total = fields.size() - notApplicable;
        Integer percentage = total == 0 ? null : (int) Math.round((present * 100.0) / total);
        return new ProfileCompleteness(total, present, missing, notAssessed, notApplicable, percentage, fields);
    }

    public record ProfileField(String key, String label, Status status, List<String> requiredFor) {
        public ProfileField {
            key = requireText(key, "field.key");
            label = requireText(label, "field.label");
            Objects.requireNonNull(status, "field.status is required");
            requiredFor = List.copyOf(Objects.requireNonNull(requiredFor, "requiredFor is required"));
            if (key.length() > 120 || label.length() > 200 || requiredFor.size() > 20
                || requiredFor.stream().anyMatch(value -> value == null || value.isBlank() || value.length() > 120)) {
                throw new IllegalArgumentException("Profile field contains invalid key, label or requiredFor values.");
            }
        }
    }
    public enum Status { PRESENT, MISSING, NOT_ASSESSED, NOT_APPLICABLE }
}

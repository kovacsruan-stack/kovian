package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IExerciseRepository extends JpaRepository<Exercise, String> {
    @Query("""
            SELECT e FROM Exercise e
            WHERE e.active = true
            AND (
                 :search IS NULL OR :search = ''
                  OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%'))
                  OR LOWER(e.instructions) LIKE LOWER(CONCAT('%', :search, '%'))
                ) ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findActiveWithOptionalSearch(@Param("search") String search, Pageable pageable);

    @Query("""
            SELECT DISTINCT e FROM Exercise e
            LEFT JOIN e.secondaryMuscleGroups smg
            WHERE e.active = true
              AND (:search IS NULL OR :search = '' OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.instructions) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.equipment) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR e.category = :category)
              AND (:muscle IS NULL OR e.primaryMuscleGroup = :muscle OR smg = :muscle)
              AND (:equipment IS NULL OR LOWER(e.equipment) LIKE LOWER(CONCAT('%', :equipment, '%')))
              AND (:difficulty IS NULL OR LOWER(e.difficulty) = LOWER(:difficulty))
              AND (:source IS NULL OR LOWER(COALESCE(e.externalSource, 'TEAM_RK')) = LOWER(:source))
              AND (:hasVideo IS NULL OR (:hasVideo = true AND e.videoUrl IS NOT NULL AND TRIM(e.videoUrl) <> '')
                   OR (:hasVideo = false AND (e.videoUrl IS NULL OR TRIM(e.videoUrl) = '')))
              AND (:hasImage IS NULL OR (:hasImage = true AND e.imageUrl IS NOT NULL AND TRIM(e.imageUrl) <> '')
                   OR (:hasImage = false AND (e.imageUrl IS NULL OR TRIM(e.imageUrl) = '')))
            ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findActiveWithFilters(
            @Param("search") String search,
            @Param("category") ExerciseCategory category,
            @Param("muscle") MuscleGroup muscle,
            @Param("equipment") String equipment,
            @Param("difficulty") String difficulty,
            @Param("source") String source,
            @Param("hasVideo") Boolean hasVideo,
            @Param("hasImage") Boolean hasImage,
            Pageable pageable);

    Page<Exercise> findAllExercisesByActiveTrue(Pageable pageable);
    java.util.List<Exercise> findAllByActiveTrue(Sort sort);
    java.util.List<Exercise> findAllByExternalSource(String externalSource);

    Page<Exercise> findAllExercisesByActiveTrueAndCategory(ExerciseCategory category, Pageable pageable);

    @Query("""
            SELECT DISTINCT e FROM Exercise e
            LEFT JOIN e.secondaryMuscleGroups smg
            WHERE e.active = true
            AND (e.primaryMuscleGroup = :muscleGroup OR smg = :muscleGroup)
            ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findAllExercisesByActiveTrueAndMuscleGroup(@Param("muscleGroup") MuscleGroup muscleGroup, Pageable pageable);

    @Query("""
            SELECT DISTINCT e FROM Exercise e
            LEFT JOIN FETCH e.secondaryMuscleGroups
            WHERE e.id = :id
            """)
    Optional<Exercise> findByIdWithSecondaryMuscles(String id);

    @Query("""
            SELECT e FROM Exercise e
            WHERE e.createdBy = :userId
            ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findAllByCreatedBy(@Param("userId") String userId, Pageable pageable);

    @Query("""
            SELECT e FROM Exercise e
            WHERE e.createdBy = :userId
            AND (
                :search IS NULL OR :search = ''
                OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(e.description) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(e.instructions) LIKE LOWER(CONCAT('%', :search, '%'))
            )
            ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findAllByCreatedByAndSearch(@Param("userId") String userId, @Param("search") String search, Pageable pageable);

    @Query("""
            SELECT e FROM Exercise e
            WHERE e.createdBy = :userId
            AND e.active = true
            ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findActiveByCreatedBy(@Param("userId") String userId, Pageable pageable);

    @Query("""
            SELECT e FROM Exercise e
            WHERE e.createdBy = :userId
            AND e.active = true
            AND (:search IS NULL OR :search = '' OR LOWER(e.name) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY e.createdDate DESC
            """)
    Page<Exercise> findActiveByCreatedByAndSearch(@Param("userId") String userId, @Param("search") String search, Pageable pageable);


    long countByVideoUrlIsNotNullAndVideoUrlNot(String value);
    long countByImageUrlIsNotNullAndImageUrlNot(String value);
    long countBySourceLicenseIsNotNullAndSourceLicenseNot(String value);
    long countByExternalSourceIsNotNullAndExternalSourceNot(String value);

    @Query(value = "SELECT COALESCE(NULLIF(TRIM(external_source), ''), 'TEAM_RK') source, COUNT(*) total, COUNT(*) FILTER (WHERE video_url IS NOT NULL AND TRIM(video_url) <> '') video_count, COUNT(*) FILTER (WHERE image_url IS NOT NULL AND TRIM(image_url) <> '') image_count FROM exercises GROUP BY COALESCE(NULLIF(TRIM(external_source), ''), 'TEAM_RK') ORDER BY COUNT(*) DESC", nativeQuery = true)
    java.util.List<Object[]> countMediaBySource();

    @Query("SELECT COUNT(e) FROM Exercise e WHERE (e.videoUrl IS NOT NULL AND TRIM(e.videoUrl) <> '') OR (e.imageUrl IS NOT NULL AND TRIM(e.imageUrl) <> '')")
    long countWithAnyMedia();

    @Query("SELECT COUNT(e) FROM Exercise e WHERE e.active = true AND e.name IN (SELECT e2.name FROM Exercise e2 WHERE e2.active = true GROUP BY e2.name HAVING COUNT(e2) > 1)")
    long countDuplicateActiveNames();

    Optional<Exercise> findByExternalSourceAndExternalId(String externalSource, String externalId);

    @Query("""
            SELECT e FROM Exercise e
            WHERE LOWER(e.name) = LOWER(:name)
            AND e.externalSource IS NULL
            ORDER BY e.createdDate ASC
            """)
    Optional<Exercise> findByExactNameWithoutExternalSource(@Param("name") String name);

    default Optional<Exercise> findByNameWithoutExternalSource(String name) {
        return findByExactNameWithoutExternalSource(name.trim());
    }
}

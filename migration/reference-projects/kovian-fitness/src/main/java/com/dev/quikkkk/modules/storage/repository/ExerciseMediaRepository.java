package com.dev.quikkkk.modules.storage.repository;
import com.dev.quikkkk.modules.storage.entity.ExerciseMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ExerciseMediaRepository extends JpaRepository<ExerciseMedia,String>{
 List<ExerciseMedia> findByExerciseIdOrderBySortOrderAscIdAsc(String exerciseId);
}

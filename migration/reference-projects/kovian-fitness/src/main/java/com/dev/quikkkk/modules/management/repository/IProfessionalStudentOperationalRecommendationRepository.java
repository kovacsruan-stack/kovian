package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalStudentOperationalRecommendation;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;
public interface IProfessionalStudentOperationalRecommendationRepository extends JpaRepository<ProfessionalStudentOperationalRecommendation,String>{
 List<ProfessionalStudentOperationalRecommendation> findByClientIdOrderByGeneratedDateDesc(String clientId);
 long countByGeneratedDateGreaterThanEqual(LocalDateTime since);
 long countByProfessionalFeedbackAndGeneratedDateGreaterThanEqual(String feedback,LocalDateTime since);
 @Query("select r from ProfessionalStudentOperationalRecommendation r where r.clientId=:clientId order by r.generatedDate desc")
 List<ProfessionalStudentOperationalRecommendation> findLearningHistory(@Param("clientId") String clientId);
 @Query("select r from ProfessionalStudentOperationalRecommendation r where r.signalFingerprint=:fingerprint and r.generatedDate>=:since order by r.generatedDate desc")
 List<ProfessionalStudentOperationalRecommendation> findByFingerprintSince(@Param("fingerprint") String fingerprint,@Param("since") LocalDateTime since);
 @Query("select r.signalFingerprint, r.professionalFeedback, count(r) from ProfessionalStudentOperationalRecommendation r where r.generatedDate>=:since and r.professionalFeedback is not null group by r.signalFingerprint,r.professionalFeedback")
 List<Object[]> aggregateFeedbackBySignal(@Param("since") LocalDateTime since);
 org.springframework.data.domain.Page<ProfessionalStudentOperationalRecommendation> findByStatusOrderByScoreDescGeneratedDateDesc(String status,org.springframework.data.domain.Pageable pageable);
 Optional<ProfessionalStudentOperationalRecommendation> findFirstByClientIdAndStatusOrderByGeneratedDateDesc(String clientId,String status);
 @Query("select r from ProfessionalStudentOperationalRecommendation r where r.status='OPEN' and r.generatedDate>=:since order by r.score desc,r.generatedDate desc")
 List<ProfessionalStudentOperationalRecommendation> findOpenSince(@Param("since") LocalDateTime since);
}
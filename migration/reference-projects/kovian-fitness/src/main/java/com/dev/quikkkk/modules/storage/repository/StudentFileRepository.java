package com.dev.quikkkk.modules.storage.repository;
import com.dev.quikkkk.modules.storage.entity.StudentFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StudentFileRepository extends JpaRepository<StudentFile,String>{
 List<StudentFile> findByClientIdOrderByCreatedDateDesc(String clientId);
}

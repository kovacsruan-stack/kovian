package com.dev.quikkkk.modules.storage.repository;
import com.dev.quikkkk.modules.storage.entity.StorageObject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface StorageObjectRepository extends JpaRepository<StorageObject,String>{
 Optional<StorageObject> findByIdAndStatus(String id,String status);
}

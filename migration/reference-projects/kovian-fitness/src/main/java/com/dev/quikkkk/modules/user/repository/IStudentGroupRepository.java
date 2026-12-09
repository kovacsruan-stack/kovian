package com.dev.quikkkk.modules.user.repository;

import com.dev.quikkkk.modules.user.entity.StudentGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IStudentGroupRepository extends JpaRepository<StudentGroup, String> {
    List<StudentGroup> findAllByActiveTrueOrderByNameAsc();
    List<StudentGroup> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}

package com.dev.quikkkk.modules.workout.controller;
import com.dev.quikkkk.modules.workout.service.ExerciseSubstitutionAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/admin/workouts/substitutions") @PreAuthorize("hasRole('ADMIN')")
public class ExerciseSubstitutionAdminController {
 private final ExerciseSubstitutionAdminService service;
 public ExerciseSubstitutionAdminController(ExerciseSubstitutionAdminService service){this.service=service;}
 @PutMapping("/exercises/{exerciseId}/profile") public Map<String,Object> profile(@PathVariable String exerciseId,@RequestBody Map<String,Object> r){return service.profile(exerciseId,r);}
 @PostMapping("/rules") public Map<String,Object> rule(@RequestBody Map<String,Object> r){return service.rule(r);}
}
package com.dev.quikkkk.modules.workout.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.workout.service.ExerciseSubstitutionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/workouts/substitutions")
@PreAuthorize("hasAnyRole('TRAINER','ADMIN','CLIENT')")
public class ExerciseSubstitutionController {
 private final ExerciseSubstitutionService service;
 public ExerciseSubstitutionController(ExerciseSubstitutionService service){this.service=service;}
 @GetMapping("/students/{clientId}/exercises/{exerciseId}")
 public List<Map<String,Object>> suggest(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@PathVariable String exerciseId,@RequestParam(required=false) String goal,@RequestParam(required=false) String restriction,@RequestParam(required=false) String equipment,@RequestParam(defaultValue="8") int limit){return service.suggest(p,clientId,exerciseId,goal,restriction,equipment,limit);}
}

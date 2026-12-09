package com.dev.quikkkk.modules.assessment.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentDto;
import com.dev.quikkkk.modules.assessment.dto.FitnessAssessmentComparisonResponse;
import com.dev.quikkkk.modules.assessment.service.FitnessAssessmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/assessments")
@Validated
public class FitnessAssessmentController {
    private final FitnessAssessmentService service;
    public FitnessAssessmentController(FitnessAssessmentService service){this.service=service;}
    @GetMapping("/client/{clientId}") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
    public PageResponse<FitnessAssessmentDto> list(@PathVariable String clientId,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="10") @Min(1) @Max(50) int size){return service.list(clientId,page,size);}
    @GetMapping("/client/{clientId}/latest") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
    public FitnessAssessmentDto latest(@PathVariable String clientId){return service.latest(clientId);}
    @GetMapping("/client/{clientId}/comparison") @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
    public FitnessAssessmentComparisonResponse compare(@PathVariable String clientId){return service.compare(clientId);}

    @PostMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public FitnessAssessmentDto create(@Valid @RequestBody FitnessAssessmentDto.Request request){return service.create(request);}
}

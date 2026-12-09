package com.dev.quikkkk.modules.commercial.controller;

import com.dev.quikkkk.modules.commercial.dto.SalesPageDto;
import com.dev.quikkkk.modules.commercial.service.ISalesPageService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/sales-pages") public class SalesPageController {
 private final ISalesPageService service; public SalesPageController(ISalesPageService service){this.service=service;}
 @GetMapping("/public/{slug}") public SalesPageDto publicPage(@PathVariable String slug){return service.publicBySlug(slug);}
 @GetMapping("/me") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public SalesPageDto me(){return service.mine();}
 @PutMapping("/me") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public SalesPageDto upsert(@Valid @RequestBody SalesPageDto.Request request){return service.upsert(request);}
}

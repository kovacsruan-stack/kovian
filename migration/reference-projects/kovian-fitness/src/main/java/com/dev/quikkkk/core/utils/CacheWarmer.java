package com.dev.quikkkk.core.utils;

import com.dev.quikkkk.modules.user.service.ISpecializationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class CacheWarmer {
    private static final Logger log=LoggerFactory.getLogger(CacheWarmer.class);
    private final ISpecializationService specializationService;
    public CacheWarmer(ISpecializationService specializationService){this.specializationService=specializationService;}
    @EventListener(ApplicationReadyEvent.class)
    public void warmupCaches(){try{log.info("Warming up caches...");specializationService.getAllActive(0,100,null);}catch(Exception e){log.warn("Cache warmup skipped because the cache backend is unavailable");}}
}

package com.dev.quikkkk.core.utils;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class PerformanceMonitor {
    private static final Logger log=LoggerFactory.getLogger(PerformanceMonitor.class);
    @Around("@annotation(org.springframework.web.bind.annotation.PostMapping)")
    public Object monitorPerformance(ProceedingJoinPoint pjp) throws Throwable {long start=System.currentTimeMillis();try{return pjp.proceed();}finally{long duration=System.currentTimeMillis()-start;if(duration>1000)log.warn("Slow requests: {} took {}ms",pjp.getSignature().getName(),duration);}}
}

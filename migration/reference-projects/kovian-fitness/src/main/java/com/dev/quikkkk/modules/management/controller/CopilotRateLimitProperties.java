package com.dev.quikkkk.modules.management.controller;
import org.springframework.boot.context.properties.ConfigurationProperties;
@ConfigurationProperties(prefix="app.copilot.rate-limit")
public record CopilotRateLimitProperties(int requestsPerMinute){public CopilotRateLimitProperties{requestsPerMinute=requestsPerMinute<=0?20:Math.min(requestsPerMinute,120);}}

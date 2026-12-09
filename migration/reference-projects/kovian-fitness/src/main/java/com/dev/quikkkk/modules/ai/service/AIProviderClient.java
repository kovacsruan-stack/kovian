package com.dev.quikkkk.modules.ai.service;

public interface AIProviderClient {
    String generate(String prompt, String model);

    default String generate(String prompt, String model, String capability) {
        return generate(prompt, model);
    }
}

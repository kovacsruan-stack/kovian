package com.dev.quikkkk.modules.commercial.service;

import com.dev.quikkkk.modules.commercial.dto.SalesPageDto;

public interface ISalesPageService { SalesPageDto publicBySlug(String slug); SalesPageDto mine(); SalesPageDto upsert(SalesPageDto.Request request); }

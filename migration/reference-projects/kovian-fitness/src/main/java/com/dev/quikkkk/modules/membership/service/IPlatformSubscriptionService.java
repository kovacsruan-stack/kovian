package com.dev.quikkkk.modules.membership.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.membership.dto.request.CreatePlatformSubscriptionRequest;
import com.dev.quikkkk.modules.membership.dto.response.PlatformSubscriptionResponse;

public interface IPlatformSubscriptionService {
    PlatformSubscriptionResponse createPending(CreatePlatformSubscriptionRequest request);
    PlatformSubscriptionResponse activate(String subscriptionId);
    PlatformSubscriptionResponse renew(String subscriptionId);
    PlatformSubscriptionResponse cancel(String subscriptionId);
    PlatformSubscriptionResponse getMySubscription();
    PageResponse<PlatformSubscriptionResponse> getAll(int page, int size);
    boolean hasActiveSubscription(String userId);
    int expireSubscriptions();
}

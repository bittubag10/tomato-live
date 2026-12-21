package com.tomatolive.support.service;

import com.tomatolive.auth.domain.ActorPrincipal;
import com.tomatolive.support.dto.request.SupportAskRequest;
import com.tomatolive.support.dto.response.SupportAskResponse;

public interface SupportService {

    SupportAskResponse ask(SupportAskRequest request, ActorPrincipal principal);
}

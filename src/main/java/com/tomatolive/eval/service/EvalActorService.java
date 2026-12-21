package com.tomatolive.eval.service;

import com.tomatolive.eval.dto.request.ProvisionActorsRequest;
import com.tomatolive.eval.dto.response.ProvisionActorsResponse;

public interface EvalActorService {

    ProvisionActorsResponse provisionActors(ProvisionActorsRequest request);
}

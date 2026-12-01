package com.dailycodebuffer.router.route;

import com.dailycodebuffer.router.route.Model.RouteSignals;
import com.dailycodebuffer.router.route.Model.VerifySignals;

/** Reads prompts and answers. Jev, or an LLM doing Jev's job. Same contract. */
public interface RouterEngine {
    RouteSignals route(String prompt);

    VerifySignals verify(String prompt, String response);
}

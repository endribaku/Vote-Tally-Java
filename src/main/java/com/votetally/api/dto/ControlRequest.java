package com.votetally.api.dto;

/**
 * Body of {@code POST /api/control}. All fields are optional; missing
 * values are filled in with the server's current defaults.
 */
public record ControlRequest(
        String  mode,         // threadlocal | atomic | synchronized | lock
        String  schedule,     // single | batch | bulk
        Integer threads,
        Integer rate,         // ballots/sec, 0 = unlimited
        String  action        // "restart" (default) or "stop"
) {}

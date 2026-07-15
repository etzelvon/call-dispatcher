package com.calldispatcher.dto.response;

import java.util.List;

public record ImportResultResponse(
        int imported,
        int skipped,
        int total,
        List<String> errors
) {}

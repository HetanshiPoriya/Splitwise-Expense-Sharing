package com.hetanshi.splitwise.group.dto;

import java.time.LocalDateTime;

/** One row in "my groups". */
public record GroupSummaryResponse(Long id, String name, Long memberCount, LocalDateTime createdAt) {
}

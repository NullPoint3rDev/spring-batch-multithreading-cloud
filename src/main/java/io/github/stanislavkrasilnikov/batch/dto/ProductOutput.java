package io.github.stanislavkrasilnikov.batch.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductOutput(
   String name,
   BigDecimal totalValue,
   LocalDateTime createdAt
) {}

package io.github.stanislavkrasilnikov.batch.dto;

import java.math.BigDecimal;

public record ProductInput(
   String name,
   BigDecimal price,
   Integer quantity
) {}

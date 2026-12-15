package com.uxplima.heads.domain;

public record Run(int rgb, int length) {

    public Run {
        if (length < 1) {
            throw new IllegalArgumentException("a run holds at least one pixel, got " + length);
        }
    }
}

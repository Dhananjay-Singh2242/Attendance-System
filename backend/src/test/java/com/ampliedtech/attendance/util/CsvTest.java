package com.ampliedtech.attendance.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class CsvTest {

    @Test
    void quotesCells_andDefusesFormulas() {
        String csv = Csv.of(List.of("Name", "Hours"), List.of(
                Arrays.asList("Singh, \"DJ\"", 8),
                Arrays.asList("=HYPERLINK(1)", null)));

        assertThat(csv).isEqualTo(
                "﻿\"Name\",\"Hours\"\r\n\"Singh, \"\"DJ\"\"\",\"8\"\r\n\"'=HYPERLINK(1)\",\r\n");
    }
}

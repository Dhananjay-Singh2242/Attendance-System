package com.ampliedtech.attendance.util;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class Csv {
    /** Tells Excel the file is UTF-8; without it names in other scripts are garbled. */
    private static final String BOM = "﻿";

    private Csv() {
    }

    public static String of(List<String> header, List<List<Object>> rows) {
        StringBuilder csv = new StringBuilder(BOM).append(line(header.toArray()));
        rows.forEach(row -> csv.append(line(row.toArray())));
        return csv.toString();
    }

    private static String line(Object[] cells) {
        return Arrays.stream(cells).map(Csv::cell).collect(Collectors.joining(",", "", "\r\n"));
    }

    private static String cell(Object value) {
        if (value == null) {
            return "";
        }
        String text = value.toString();
        // Spreadsheets run text starting with these as a formula, and names are typed in by people
        if (value instanceof String && !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}

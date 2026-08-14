package com.studentos.coding.dto;

import java.time.LocalDate;

public record ActivityDayDTO(
        LocalDate date,
        int solved) {
}

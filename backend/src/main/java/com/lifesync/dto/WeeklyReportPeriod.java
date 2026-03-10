package com.lifesync.dto;

import lombok.*;

import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class WeeklyReportPeriod {
    private LocalDate startDate;
    private LocalDate endDate;
}

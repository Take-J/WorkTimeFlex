package com.example.app.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class DailyAttendanceSummary {
	private Long userId;
	private String employeeCode;
	private String username;
	private LocalDate workDate;
	private Attendance.Status status;
	private LocalDateTime clockInTime;
	private LocalDateTime clockOutTime;
	private int totalBreakMinutes;
	private int workMinutes;
}
package com.example.app.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class Attendance {
	private Long id;
	private Long userId;
	private LocalDate workDate;
	private LocalDateTime clockInTime;
	private LocalDateTime clockOutTime;
	private int totalBreakMinutes = 0;
	private int workMinutes = 0;
	private Status status = Status.BEFORE_WORK;
	private LocalDateTime breakStartTime;
	private String note;

	public enum Status {
		BEFORE_WORK, WORKING, BREAKING, LEFT
	}
}
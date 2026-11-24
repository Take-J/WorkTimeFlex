package com.example.app.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class AttendanceCorrectionRequest {
	private Long id;
	private Long userId;
	private LocalDate workDate;
	private LocalDateTime requestedClockIn;
	private LocalDateTime requestedClockOut;
	private int requestedBreakMinutes = 0;
	private Attendance.Status requestedStatus = Attendance.Status.LEFT;
	private String reason;
	private RequestStatus status = RequestStatus.PENDING;
	private Long reviewedBy;
	private LocalDateTime reviewedAt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	// 一覧表示用の結合フィールド（任意）
	private String employeeCode;
	private String username;
	private String reviewerName;

	public enum RequestStatus {
		PENDING, APPROVED, REJECTED
	}
}
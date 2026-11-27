package com.example.app.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.app.mapper.AttendanceCorrectionRequestMapper;
import com.example.app.model.Attendance;
import com.example.app.model.AttendanceCorrectionRequest;
import com.example.app.model.User;

@ExtendWith(MockitoExtension.class)
class AttendanceCorrectionServiceTest {

	@Mock
	private AttendanceCorrectionRequestMapper requestMapper;
	@Mock
	private AttendanceService attendanceService;

	private AttendanceCorrectionService correctionService;

	@BeforeEach
	void setUp() {
		correctionService = new AttendanceCorrectionService(requestMapper, attendanceService);
	}

	@Test
	void submitRequest_validatesReasonAndTimes() {
		assertThrows(IllegalArgumentException.class, () -> correctionService.submitRequest(
				1L, LocalDate.of(2026, 11, 20), "09:00", "18:00", 60, Attendance.Status.LEFT, "   "));

		assertThrows(IllegalArgumentException.class, () -> correctionService.submitRequest(
				1L, LocalDate.of(2026, 11, 20), "09:00", "18:00", 60, Attendance.Status.LEFT, "あ".repeat(256)));

		assertThrows(IllegalArgumentException.class, () -> correctionService.submitRequest(
				1L, LocalDate.of(2026, 11, 20), "18:00", "09:00", 60, Attendance.Status.LEFT, "逆転"));

		correctionService.submitRequest(
				1L, LocalDate.of(2026, 11, 20), "09:00", "18:00", 60, Attendance.Status.LEFT, "打刻忘れ");
		verify(requestMapper).insert(any(AttendanceCorrectionRequest.class));
	}

	@Test
	void approveRequest_preventsDoubleApprovalAndAppliesAttendance() {
		User reviewer = new User();
		reviewer.setId(2L);
		reviewer.setRoleId(3L);
		when(attendanceService.getRoleLevel(reviewer)).thenReturn(6);
		when(attendanceService.canEditAttendance(6)).thenReturn(true);

		AttendanceCorrectionRequest pending = new AttendanceCorrectionRequest();
		pending.setId(10L);
		pending.setUserId(4L);
		pending.setWorkDate(LocalDate.of(2026, 11, 20));
		pending.setRequestedClockIn(LocalDateTime.of(2026, 11, 20, 9, 0));
		pending.setRequestedClockOut(LocalDateTime.of(2026, 11, 20, 18, 0));
		pending.setRequestedBreakMinutes(60);
		pending.setRequestedStatus(Attendance.Status.LEFT);
		pending.setReason("打刻忘れ");
		pending.setStatus(AttendanceCorrectionRequest.RequestStatus.PENDING);

		when(requestMapper.findById(10L)).thenReturn(Optional.of(pending));
		when(requestMapper.updateReviewStatus(10L, AttendanceCorrectionRequest.RequestStatus.APPROVED, 2L))
				.thenReturn(1);

		correctionService.approveRequest(10L, reviewer);

		verify(requestMapper).rejectOtherPendingByUserAndDate(4L, LocalDate.of(2026, 11, 20), 10L, 2L);
		verify(attendanceService).updateDailyAttendance(
				reviewer, 4L, LocalDate.of(2026, 11, 20), "09:00", "18:00", 60, Attendance.Status.LEFT, "申請#10 承認: 打刻忘れ");
	}

	@Test
	void approveRequest_throwsWhenConcurrentUpdateHappened() {
		User reviewer = new User();
		reviewer.setId(2L);
		reviewer.setRoleId(3L);
		when(attendanceService.getRoleLevel(reviewer)).thenReturn(6);
		when(attendanceService.canEditAttendance(6)).thenReturn(true);

		AttendanceCorrectionRequest pending = new AttendanceCorrectionRequest();
		pending.setId(10L);
		pending.setStatus(AttendanceCorrectionRequest.RequestStatus.PENDING);

		when(requestMapper.findById(10L)).thenReturn(Optional.of(pending));
		when(requestMapper.updateReviewStatus(10L, AttendanceCorrectionRequest.RequestStatus.APPROVED, 2L))
				.thenReturn(0);

		assertThrows(IllegalStateException.class, () -> correctionService.approveRequest(10L, reviewer));
	}
}

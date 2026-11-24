package com.example.app.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.mapper.AttendanceCorrectionRequestMapper;
import com.example.app.model.Attendance;
import com.example.app.model.AttendanceCorrectionRequest;
import com.example.app.model.User;

@Service
public class AttendanceCorrectionService {

	private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

	private final AttendanceCorrectionRequestMapper requestMapper;
	private final AttendanceService attendanceService;

	public AttendanceCorrectionService(
			AttendanceCorrectionRequestMapper requestMapper,
			AttendanceService attendanceService) {
		this.requestMapper = requestMapper;
		this.attendanceService = attendanceService;
	}

	@Transactional
	public void submitRequest(
			Long applicantUserId,
			LocalDate workDate,
			String clockInStr,
			String clockOutStr,
			int breakMinutes,
			Attendance.Status requestedStatus,
			String reason) {

		if (applicantUserId == null || workDate == null) {
			throw new IllegalArgumentException("申請ユーザーと対象日は必須です。");
		}
		if (reason == null || reason.isBlank()) {
			throw new IllegalArgumentException("申請理由を入力してください。");
		}
		if (breakMinutes < 0) {
			throw new IllegalArgumentException("休憩合計時間は0分以上で入力してください。");
		}

		LocalDateTime clockIn = (clockInStr != null && !clockInStr.isBlank())
				? workDate.atTime(LocalTime.parse(clockInStr))
				: null;
		LocalDateTime clockOut = (clockOutStr != null && !clockOutStr.isBlank())
				? workDate.atTime(LocalTime.parse(clockOutStr))
				: null;

		if (clockIn != null && clockOut != null && clockOut.isBefore(clockIn)) {
			throw new IllegalArgumentException("希望退勤時刻は希望出勤時刻より後に設定してください。");
		}

		Attendance.Status effectiveStatus = (requestedStatus != null)
				? requestedStatus
				: (clockOut != null ? Attendance.Status.LEFT : Attendance.Status.WORKING);

		validateStatusAndTimes(effectiveStatus, clockIn, clockOut);

		AttendanceCorrectionRequest req = new AttendanceCorrectionRequest();
		req.setUserId(applicantUserId);
		req.setWorkDate(workDate);
		req.setRequestedClockIn(clockIn);
		req.setRequestedClockOut(clockOut);
		req.setRequestedBreakMinutes(breakMinutes);
		req.setRequestedStatus(effectiveStatus);
		req.setReason(reason.trim());
		req.setStatus(AttendanceCorrectionRequest.RequestStatus.PENDING);

		requestMapper.insert(req);
	}

	private void validateStatusAndTimes(
			Attendance.Status status,
			LocalDateTime clockIn,
			LocalDateTime clockOut) {
		if (status == Attendance.Status.LEFT && clockOut == null) {
			throw new IllegalArgumentException("ステータスがLEFT（退勤済）の場合は退勤時刻を入力してください。");
		}
		if ((status == Attendance.Status.WORKING || status == Attendance.Status.BREAKING) && clockOut != null) {
			throw new IllegalArgumentException("出勤中・休憩中のステータスでは退勤時刻を入力できません。");
		}
		if (status == Attendance.Status.BEFORE_WORK && (clockIn != null || clockOut != null)) {
			throw new IllegalArgumentException("未出勤（BEFORE_WORK）のステータスでは出勤・退勤時刻を入力できません。");
		}
	}

	public List<AttendanceCorrectionRequest> getMyRequests(Long userId) {
		return requestMapper.findByUserId(userId);
	}

	public List<AttendanceCorrectionRequest> getPendingRequests() {
		return requestMapper.findPendingWithUserInfo();
	}

	public List<AttendanceCorrectionRequest> getReviewedRequests() {
		return requestMapper.findReviewedWithUserInfo();
	}

	@Transactional
	public void approveRequest(Long requestId, User reviewer) {
		int reviewerLevel = attendanceService.getRoleLevel(reviewer);
		if (!attendanceService.canEditAttendance(reviewerLevel)) {
			throw new SecurityException("勤怠修正申請を承認する権限がありません。");
		}

		AttendanceCorrectionRequest req = requestMapper.findById(requestId)
				.orElseThrow(() -> new IllegalArgumentException("対象の修正申請が見つかりません。"));

		if (req.getStatus() != AttendanceCorrectionRequest.RequestStatus.PENDING) {
			throw new IllegalStateException("すでに処理済みの申請です。");
		}

		int updated = requestMapper.updateReviewStatus(
				requestId,
				AttendanceCorrectionRequest.RequestStatus.APPROVED,
				reviewer.getId());
		if (updated == 0) {
			throw new IllegalStateException("申請の更新に失敗しました（すでに処理済みの可能性があります）。");
		}

		// 同日・同ユーザーの他PENDING申請は自動却下
		requestMapper.rejectOtherPendingByUserAndDate(
				req.getUserId(),
				req.getWorkDate(),
				req.getId(),
				reviewer.getId());

		String clockInStr = req.getRequestedClockIn() != null
				? req.getRequestedClockIn().toLocalTime().format(HH_MM)
				: null;
		String clockOutStr = req.getRequestedClockOut() != null
				? req.getRequestedClockOut().toLocalTime().format(HH_MM)
				: null;
		String note = "申請#" + req.getId() + " 承認: " + req.getReason();

		attendanceService.updateDailyAttendance(
				reviewer,
				req.getUserId(),
				req.getWorkDate(),
				clockInStr,
				clockOutStr,
				req.getRequestedBreakMinutes(),
				req.getRequestedStatus(),
				note);
	}

	@Transactional
	public void rejectRequest(Long requestId, User reviewer) {
		int reviewerLevel = attendanceService.getRoleLevel(reviewer);
		if (!attendanceService.canEditAttendance(reviewerLevel)) {
			throw new SecurityException("勤怠修正申請を却下する権限がありません。");
		}

		AttendanceCorrectionRequest req = requestMapper.findById(requestId)
				.orElseThrow(() -> new IllegalArgumentException("対象の修正申請が見つかりません。"));

		if (req.getStatus() != AttendanceCorrectionRequest.RequestStatus.PENDING) {
			throw new IllegalStateException("すでに処理済みの申請です。");
		}

		int updated = requestMapper.updateReviewStatus(
				requestId,
				AttendanceCorrectionRequest.RequestStatus.REJECTED,
				reviewer.getId());
		if (updated == 0) {
			throw new IllegalStateException("申請の更新に失敗しました（すでに処理済みの可能性があります）。");
		}
	}
}
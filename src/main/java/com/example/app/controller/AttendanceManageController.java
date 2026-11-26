package com.example.app.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.app.mapper.UserMapper;
import com.example.app.model.Attendance;
import com.example.app.model.AttendanceCorrectionRequest;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;
import com.example.app.service.AttendanceCorrectionService;
import com.example.app.service.AttendanceService;

@Controller
public class AttendanceManageController {

	private static final int DEFAULT_REVIEWED_HISTORY_LIMIT = 10;

	private final AttendanceService attendanceService;
	private final AttendanceCorrectionService correctionService;
	private final UserMapper userMapper;

	public AttendanceManageController(
			AttendanceService attendanceService,
			AttendanceCorrectionService correctionService,
			UserMapper userMapper) {
		this.attendanceService = attendanceService;
		this.correctionService = correctionService;
		this.userMapper = userMapper;
	}

	@GetMapping("/attendance/manage")
	public String showManagePage(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "userId", required = false) Long targetUserId,
			@RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
			HttpSession session,
			Model model) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		boolean canViewAll = roleLevel >= 5 || attendanceService.canViewAllAttendances(roleLevel);
		boolean canExport = roleLevel >= 6;
		boolean canEdit = attendanceService.canEditAttendance(roleLevel);

		if (!canViewAll && !canEdit) {
			return "redirect:/history";
		}

		YearMonth targetYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);

		List<User> users = userMapper.findAll();
		List<DailyAttendanceSummary> dailySummaries;
		boolean isAllUsersView = false;

		if (canViewAll && targetUserId == null) {
			dailySummaries = attendanceService.getAllDailySummaries(targetYM);
			isAllUsersView = true;
		} else {
			Long effectiveUserId = (targetUserId != null) ? targetUserId : loginUser.getId();
			dailySummaries = attendanceService.getDailySummaries(effectiveUserId, targetYM);
			targetUserId = effectiveUserId;
		}

		int totalWorkMinutes = dailySummaries.stream()
				.mapToInt(DailyAttendanceSummary::getWorkMinutes)
				.sum();
		List<AttendanceCorrectionRequest> pendingRequests = canEdit
				? correctionService.getPendingRequests()
				: Collections.emptyList();

		List<AttendanceCorrectionRequest> reviewedRequests = canEdit
				? correctionService.getReviewedRequests()
				: Collections.emptyList();

		model.addAttribute("dailySummaries", dailySummaries);
		model.addAttribute("targetYM", targetYM.toString());
		model.addAttribute("users", users);
		model.addAttribute("selectedUserId", targetUserId);
		model.addAttribute("isAllUsersView", isAllUsersView);
		model.addAttribute("canViewAll", canViewAll);
		model.addAttribute("canExport", canExport);
		model.addAttribute("canEdit", canEdit);
		model.addAttribute("roleLevel", roleLevel);
		model.addAttribute("totalHours", totalWorkMinutes / 60.0);
		model.addAttribute("pendingRequests", pendingRequests);
		model.addAttribute("reviewedRequests", reviewedRequests);
		model.addAttribute("showAll", showAll);
		model.addAttribute("defaultHistoryLimit", DEFAULT_REVIEWED_HISTORY_LIMIT);
		return "attendance-manage";
	}

	@PostMapping("/attendance/manage/requests/{id}/approve")
	public String approveRequest(
			@PathVariable("id") Long requestId,
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "filterUserId", required = false) Long filterUserId,
			@RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		if (!attendanceService.canEditAttendance(roleLevel)) {
			redirectAttributes.addFlashAttribute("errorMessage", "修正申請を承認する権限がありません（レベル6以上が必要）。");
			return buildManageRedirectUrl(yearMonthStr, filterUserId, showAll);
		}

		try {
			correctionService.approveRequest(requestId, loginUser);
			redirectAttributes.addFlashAttribute("successMessage", "修正申請 #" + requestId + " を承認し、勤怠データに反映しました。");
		} catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "承認に失敗しました: " + e.getMessage());
		}

		return buildManageRedirectUrl(yearMonthStr, filterUserId, showAll);
	}

	@PostMapping("/attendance/manage/requests/{id}/reject")
	public String rejectRequest(
			@PathVariable("id") Long requestId,
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "filterUserId", required = false) Long filterUserId,
			@RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		if (!attendanceService.canEditAttendance(roleLevel)) {
			redirectAttributes.addFlashAttribute("errorMessage", "修正申請を却下する権限がありません（レベル6以上が必要）。");
			return buildManageRedirectUrl(yearMonthStr, filterUserId, showAll);
		}

		try {
			correctionService.rejectRequest(requestId, loginUser);
			redirectAttributes.addFlashAttribute("successMessage", "修正申請 #" + requestId + " を却下しました。");
		} catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "却下に失敗しました: " + e.getMessage());
		}

		return buildManageRedirectUrl(yearMonthStr, filterUserId, showAll);
	}

	private String buildManageRedirectUrl(String yearMonthStr, Long filterUserId, boolean showAll) {
		StringBuilder redirectUrl = new StringBuilder("redirect:/attendance/manage");
		boolean hasParam = false;
		if (yearMonthStr != null && !yearMonthStr.isBlank()) {
			redirectUrl.append("?yearMonth=").append(yearMonthStr);
			hasParam = true;
		}
		if (filterUserId != null) {
			redirectUrl.append(hasParam ? "&" : "?").append("userId=").append(filterUserId);
			hasParam = true;
		}
		if (showAll) {
			redirectUrl.append(hasParam ? "&" : "?").append("showAll=true");
		}
		return redirectUrl.toString();
	}

	@GetMapping("/attendance/manage/export")
	public void exportManageCsv(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "userId", required = false) Long targetUserId,
			HttpSession session,
			HttpServletResponse response) throws IOException {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "ログインしていません。");
			return;
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		boolean canViewAll = roleLevel >= 5 || attendanceService.canViewAllAttendances(roleLevel);
		boolean canExport = roleLevel >= 6;

		if (!canExport) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSV出力権限がありません。");
			return;
		}

		YearMonth targetYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);

		List<DailyAttendanceSummary> dailySummaries;
		boolean isAllUsersView = false;

		if (canViewAll && targetUserId == null) {
			dailySummaries = attendanceService.getAllDailySummaries(targetYM);
			isAllUsersView = true;
		} else {
			Long effectiveUserId = (targetUserId != null) ? targetUserId : loginUser.getId();
			dailySummaries = attendanceService.getDailySummaries(effectiveUserId, targetYM);
		}

		String filename = isAllUsersView
				? "attendance_all_" + targetYM + ".csv"
				: "attendance_user_" + targetYM + ".csv";

		response.setContentType("text/csv; charset=UTF-8");
		response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");

		try (PrintWriter writer = response.getWriter()) {
			writer.write('\ufeff');
			if (isAllUsersView) {
				writer.println("社員番号,氏名,日付,ステータス,出勤時間,退勤時間,休憩合計(分),勤務時間(分)");
				for (DailyAttendanceSummary d : dailySummaries) {
					writer.printf("%s,%s,%s,%s,%s,%s,%d,%d\n",
							escapeCsv(d.getEmployeeCode()),
							escapeCsv(d.getUsername()),
							d.getWorkDate(),
							d.getStatus(),
							d.getClockInTime() != null ? d.getClockInTime() : "",
							d.getClockOutTime() != null ? d.getClockOutTime() : "",
							d.getTotalBreakMinutes(),
							d.getWorkMinutes());
				}
			} else {
				writer.println("日付,ステータス,出勤時間,退勤時間,休憩合計(分),勤務時間(分)");
				for (DailyAttendanceSummary d : dailySummaries) {
					writer.printf("%s,%s,%s,%s,%d,%d\n",
							d.getWorkDate(),
							d.getStatus(),
							d.getClockInTime() != null ? d.getClockInTime() : "",
							d.getClockOutTime() != null ? d.getClockOutTime() : "",
							d.getTotalBreakMinutes(),
							d.getWorkMinutes());
				}
			}
		}
	}

	private String escapeCsv(String val) {
		if (val == null) {
			return "";
		}
		if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
			return "\"" + val.replace("\"", "\"\"") + "\"";
		}
		return val;
	}

	@PostMapping("/attendance/manage/update")
	public String updateAttendance(
			@RequestParam("targetUserId") Long targetUserId,
			@RequestParam("workDate") String workDateStr,
			@RequestParam(value = "clockInTime", required = false) String clockInTime,
			@RequestParam(value = "clockOutTime", required = false) String clockOutTime,
			@RequestParam(value = "totalBreakMinutes", defaultValue = "0") int totalBreakMinutes,
			@RequestParam(value = "status", required = false) Attendance.Status status,
			@RequestParam(value = "note", required = false) String note,
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "filterUserId", required = false) Long filterUserId,
			@RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		if (!attendanceService.canEditAttendance(roleLevel)) {
			redirectAttributes.addFlashAttribute("errorMessage", "勤怠修正権限がありません（レベル6以上が必要）。");
			return "redirect:/attendance/manage";
		}

		try {
			LocalDate workDate = LocalDate.parse(workDateStr);
			attendanceService.updateDailyAttendance(
					loginUser,
					targetUserId,
					workDate,
					clockInTime,
					clockOutTime,
					totalBreakMinutes,
					status,
					note);
			redirectAttributes.addFlashAttribute("successMessage", workDate + " の勤怠データを修正しました。");
		} catch (SecurityException | IllegalArgumentException | java.time.format.DateTimeParseException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "修正に失敗しました: " + e.getMessage());
		}

		return buildManageRedirectUrl(yearMonthStr, filterUserId, showAll);
	}
}
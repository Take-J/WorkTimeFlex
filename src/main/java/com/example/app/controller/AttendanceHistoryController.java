package com.example.app.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.app.model.Attendance;
import com.example.app.model.AttendanceCorrectionRequest;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;
import com.example.app.service.AttendanceCorrectionService;
import com.example.app.service.AttendanceService;

@Controller
public class AttendanceHistoryController {

	private final AttendanceService attendanceService;
	private final AttendanceCorrectionService correctionService;

	public AttendanceHistoryController(
			AttendanceService attendanceService,
			AttendanceCorrectionService correctionService) {
		this.attendanceService = attendanceService;
		this.correctionService = correctionService;
	}

	@GetMapping("/history")
	public String showHistory(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			HttpSession session,
			Model model) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		boolean canManageAttendance = roleLevel >= 5
				|| attendanceService.canViewAllAttendances(roleLevel)
				|| attendanceService.canEditAttendance(roleLevel);

		YearMonth targetYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);

		List<DailyAttendanceSummary> dailySummaries = attendanceService.getDailySummaries(loginUser.getId(), targetYM);

		int totalWorkMinutes = dailySummaries.stream()
				.mapToInt(DailyAttendanceSummary::getWorkMinutes)
				.sum();
		int prescribedMinutes = attendanceService.calculatePrescribedMinutes(targetYM);
		int overtimeMinutes = Math.max(0, totalWorkMinutes - prescribedMinutes);
		int deficitMinutes = Math.max(0, prescribedMinutes - totalWorkMinutes);

		List<AttendanceCorrectionRequest> myRequests = correctionService.getMyRequests(loginUser.getId());

		model.addAttribute("dailySummaries", dailySummaries);
		model.addAttribute("targetYM", targetYM.toString());
		model.addAttribute("prescribedHours", prescribedMinutes / 60.0);
		model.addAttribute("totalHours", totalWorkMinutes / 60.0);
		model.addAttribute("overtimeHours", overtimeMinutes / 60.0);
		model.addAttribute("deficitHours", deficitMinutes / 60.0);
		model.addAttribute("canManageAttendance", canManageAttendance);
		model.addAttribute("myRequests", myRequests);

		return "history";
	}

	@PostMapping("/history/correction-request")
	public String submitCorrectionRequest(
			@RequestParam("workDate") String workDateStr,
			@RequestParam(value = "requestedClockIn", required = false) String requestedClockIn,
			@RequestParam(value = "requestedClockOut", required = false) String requestedClockOut,
			@RequestParam(value = "requestedBreakMinutes", defaultValue = "0") int requestedBreakMinutes,
			@RequestParam(value = "requestedStatus", required = false) Attendance.Status requestedStatus,
			@RequestParam("reason") String reason,
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		try {
			LocalDate workDate = LocalDate.parse(workDateStr);
			correctionService.submitRequest(
					loginUser.getId(),
					workDate,
					requestedClockIn,
					requestedClockOut,
					requestedBreakMinutes,
					requestedStatus,
					reason);
			redirectAttributes.addFlashAttribute("successMessage", workDate + " の勤怠修正申請を送信しました。");
		} catch (IllegalArgumentException | DateTimeParseException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "申請に失敗しました: " + e.getMessage());
		}

		if (yearMonthStr != null && !yearMonthStr.isBlank()) {
			YearMonth redirectYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);
			return "redirect:/history?yearMonth=" + redirectYM;
		}
		return "redirect:/history";
	}

	@GetMapping("/history/export")
	public void exportCsv(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			HttpSession session,
			HttpServletResponse response) throws IOException {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "ログインしていません。");
			return;
		}

		YearMonth targetYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);

		List<DailyAttendanceSummary> dailySummaries = attendanceService.getDailySummaries(loginUser.getId(), targetYM);

		response.setContentType("text/csv; charset=UTF-8");
		response.setHeader("Content-Disposition", "attachment; filename=\"attendance_" + targetYM + ".csv\"");

		try (PrintWriter writer = response.getWriter()) {
			writer.write('\ufeff');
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
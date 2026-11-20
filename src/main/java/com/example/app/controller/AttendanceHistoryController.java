package com.example.app.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.YearMonth;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;
import com.example.app.service.AttendanceService;

@Controller
public class AttendanceHistoryController {

	private final AttendanceService attendanceService;

	public AttendanceHistoryController(AttendanceService attendanceService) {
		this.attendanceService = attendanceService;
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

		YearMonth targetYM = (yearMonthStr != null && !yearMonthStr.isEmpty())
				? YearMonth.parse(yearMonthStr)
				: YearMonth.now();

		List<DailyAttendanceSummary> dailySummaries = attendanceService.getDailySummaries(loginUser.getId(), targetYM);

		int totalWorkMinutes = dailySummaries.stream()
				.mapToInt(DailyAttendanceSummary::getWorkMinutes)
				.sum();
		int prescribedMinutes = targetYM.lengthOfMonth() * 8 * 60;
		int overtimeMinutes = Math.max(0, totalWorkMinutes - prescribedMinutes);
		int deficitMinutes = Math.max(0, prescribedMinutes - totalWorkMinutes);

		model.addAttribute("dailySummaries", dailySummaries);
		model.addAttribute("targetYM", targetYM.toString());
		model.addAttribute("totalHours", totalWorkMinutes / 60.0);
		model.addAttribute("overtimeHours", overtimeMinutes / 60.0);
		model.addAttribute("deficitHours", deficitMinutes / 60.0);
		model.addAttribute("canManageAttendance", canManageAttendance);

		return "history";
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

		YearMonth targetYM = (yearMonthStr != null && !yearMonthStr.isEmpty())
				? YearMonth.parse(yearMonthStr)
				: YearMonth.now();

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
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
import org.springframework.web.util.UriComponentsBuilder;

import com.example.app.model.Attendance;
import com.example.app.model.AttendanceCorrectionRequest;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;
import com.example.app.service.AttendanceCorrectionService;
import com.example.app.service.AttendanceService;
import com.example.app.service.CsvUtils;

@Controller
public class AttendanceHistoryController {

	private static final int DEFAULT_MY_REQUEST_LIMIT = 10;

	private final AttendanceService attendanceService;
	private final AttendanceCorrectionService correctionService;

	public AttendanceHistoryController(
			AttendanceService attendanceService,
			AttendanceCorrectionService correctionService) {
		this.attendanceService = attendanceService;
		this.correctionService = correctionService;
	}

	@GetMapping("/history")
	public String showHistoryPage(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
			HttpSession session,
			Model model) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		int roleLevel = attendanceService.getRoleLevel(loginUser);
		boolean canManageAttendance = attendanceService.canManageAttendance(roleLevel);

		YearMonth targetYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);
		List<DailyAttendanceSummary> dailySummaries = attendanceService.getDailySummaries(loginUser.getId(), targetYM);

		int totalWorkMinutes = dailySummaries.stream()
				.mapToInt(DailyAttendanceSummary::getWorkMinutes)
				.sum();
		int prescribedMinutes = attendanceService.calculatePrescribedMinutes(targetYM);
		int overtimeMinutes = Math.max(0, totalWorkMinutes - prescribedMinutes);
		int deficitMinutes = Math.max(0, prescribedMinutes - totalWorkMinutes);

		Integer requestLimit = showAll ? null : DEFAULT_MY_REQUEST_LIMIT;
		List<AttendanceCorrectionRequest> myRequests = correctionService.getMyRequests(loginUser.getId(), requestLimit);

		model.addAttribute("dailySummaries", dailySummaries);
		model.addAttribute("targetYM", targetYM.toString());
		model.addAttribute("prescribedHours", prescribedMinutes / 60.0);
		model.addAttribute("totalHours", totalWorkMinutes / 60.0);
		model.addAttribute("overtimeHours", overtimeMinutes / 60.0);
		model.addAttribute("deficitHours", deficitMinutes / 60.0);
		model.addAttribute("canManageAttendance", canManageAttendance);
		model.addAttribute("myRequests", myRequests);
		model.addAttribute("showAll", showAll);
		model.addAttribute("defaultHistoryLimit", DEFAULT_MY_REQUEST_LIMIT);
		return "history";
	}

	@PostMapping("/history/correction-requests")
	public String submitCorrectionRequest(
			@RequestParam("workDate") String workDateStr,
			@RequestParam(value = "clockInTime", required = false) String clockInStr,
			@RequestParam(value = "clockOutTime", required = false) String clockOutStr,
			@RequestParam(value = "breakMinutes", defaultValue = "0") int breakMinutes,
			@RequestParam(value = "requestedStatus", required = false) Attendance.Status requestedStatus,
			@RequestParam("reason") String reason,
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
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
					clockInStr,
					clockOutStr,
					breakMinutes,
					requestedStatus,
					reason);
			redirectAttributes.addFlashAttribute("successMessage", workDate + " の修正申請を送信しました。");
		} catch (IllegalArgumentException | IllegalStateException | DateTimeParseException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "申請に失敗しました: " + e.getMessage());
		}

		return buildHistoryRedirectUrl(yearMonthStr, showAll);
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
			CsvUtils.writeDailySummaryCsv(writer, dailySummaries, false);
		}
	}

	private String buildHistoryRedirectUrl(String yearMonthStr, boolean showAll) {
		UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/history");
		if (yearMonthStr != null && !yearMonthStr.isBlank()) {
			YearMonth safeYM = attendanceService.parseYearMonthOrCurrent(yearMonthStr);
			builder.queryParam("yearMonth", safeYM.toString());
		}
		if (showAll) {
			builder.queryParam("showAll", true);
		}
		return "redirect:" + builder.toUriString();
	}
}

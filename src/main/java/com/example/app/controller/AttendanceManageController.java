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

import com.example.app.mapper.UserMapper;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;
import com.example.app.service.AttendanceService;

@Controller
public class AttendanceManageController {

	private final AttendanceService attendanceService;
	private final UserMapper userMapper;

	public AttendanceManageController(AttendanceService attendanceService, UserMapper userMapper) {
		this.attendanceService = attendanceService;
		this.userMapper = userMapper;
	}

	@GetMapping("/attendance/manage")
	public String showManagePage(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			@RequestParam(value = "userId", required = false) Long targetUserId,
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

		YearMonth targetYM = (yearMonthStr != null && !yearMonthStr.isEmpty())
				? YearMonth.parse(yearMonthStr)
				: YearMonth.now();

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

		return "attendance-manage";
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

		YearMonth targetYM = (yearMonthStr != null && !yearMonthStr.isEmpty())
				? YearMonth.parse(yearMonthStr)
				: YearMonth.now();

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
}
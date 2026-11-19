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

import com.example.app.model.Attendance;
import com.example.app.model.User;
import com.example.app.service.AttendanceService;

@Controller
public class AttendanceHistoryController {

	private final AttendanceService attendanceService;

	public AttendanceHistoryController(AttendanceService attendanceService) {
		this.attendanceService = attendanceService;
	}

	// 勤怠履歴・月次集計画面の表示
	@GetMapping("/history")
	public String showHistory(
			@RequestParam(value = "yearMonth", required = false) String yearMonthStr,
			HttpSession session,
			Model model) {

		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return "redirect:/login";
		}

		// 対象月の決定（指定がなければ今月）
		YearMonth targetYM = (yearMonthStr != null && !yearMonthStr.isEmpty())
				? YearMonth.parse(yearMonthStr)
				: YearMonth.now();

		// 指定月の勤怠データを取得（※ServiceやMapperに月別取得メソッドがある想定、あるいは全件からフィルタ）
		// ここでは例として当月の開始日〜終了日を想定した処理、またはサービスクラス経由で取得
		List<Attendance> attendances = attendanceService.getMonthlyAttendances(loginUser.getId(), targetYM);

		// 月次集計の計算（総労働時間、残業時間、不足時間など）
		int totalWorkMinutes = attendances.stream()
				.mapToInt(Attendance::getWorkMinutes)
				.sum();
		// 簡易的な所定労働時間の計算（例: 営業日数 × 8時間 = 480分）
		int prescribedMinutes = targetYM.lengthOfMonth() * 8 * 60; // 簡易計算
		int overtimeMinutes = Math.max(0, totalWorkMinutes - prescribedMinutes);
		int deficitMinutes = Math.max(0, prescribedMinutes - totalWorkMinutes);

		model.addAttribute("attendances", attendances);
		model.addAttribute("targetYM", targetYM.toString());
		model.addAttribute("totalHours", totalWorkMinutes / 60.0);
		model.addAttribute("overtimeHours", overtimeMinutes / 60.0);
		model.addAttribute("deficitHours", deficitMinutes / 60.0);

		return "history";
	}

	// CSVエクスポート機能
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

		List<Attendance> attendances = attendanceService.getMonthlyAttendances(loginUser.getId(), targetYM);

		// CSVレスポンスの設定
		response.setContentType("text/csv; charset=UTF-8");
		response.setHeader("Content-Disposition", "attachment; filename=\"attendance_" + targetYM + ".csv\"");

		try (PrintWriter writer = response.getWriter()) {
			// BOM出力（Excelで文字化けしないようにするため）
			writer.write('\ufeff');

			// ヘッダー
			writer.println("日付,ステータス,出勤時間,退勤時間,休憩合計(分),勤務時間(分)");

			// データ行
			for (Attendance a : attendances) {
				writer.printf("%s,%s,%s,%s,%d,%d\n",
						a.getWorkDate(),
						a.getStatus(),
						a.getClockInTime() != null ? a.getClockInTime() : "",
						a.getClockOutTime() != null ? a.getClockOutTime() : "",
						a.getTotalBreakMinutes(),
						a.getWorkMinutes());
			}
		}
	}
}

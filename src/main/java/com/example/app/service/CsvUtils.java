package com.example.app.service;

import java.io.PrintWriter;
import java.util.List;

import com.example.app.model.DailyAttendanceSummary;

public final class CsvUtils {

	private CsvUtils() {
	}

	/**
	 * CSV セルのエスケープおよび数式インジェクション対策
	 */
	public static String escapeCsv(String val) {
		if (val == null) {
			return "";
		}
		String sanitized = val;
		boolean formulaPrefix = !sanitized.isEmpty() && isFormulaTrigger(sanitized.charAt(0));
		if (formulaPrefix) {
			sanitized = "'" + sanitized;
		}
		if (formulaPrefix || sanitized.contains(",") || sanitized.contains("\"")
				|| sanitized.contains("\n") || sanitized.contains("\r")) {
			return "\"" + sanitized.replace("\"", "\"\"") + "\"";
		}
		return sanitized;
	}

	private static boolean isFormulaTrigger(char c) {
		return c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r';
	}

	public static void writeDailySummaryCsv(
			PrintWriter writer,
			List<DailyAttendanceSummary> summaries,
			boolean includeUserColumns) {
		writer.write('\ufeff');
		if (includeUserColumns) {
			writer.println("社員番号,氏名,日付,ステータス,出勤時間,退勤時間,休憩合計(分),勤務時間(分)");
			for (DailyAttendanceSummary d : summaries) {
				writer.printf("%s,%s,%s,%s,%s,%s,%d,%d%n",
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
			for (DailyAttendanceSummary d : summaries) {
				writer.printf("%s,%s,%s,%s,%d,%d%n",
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

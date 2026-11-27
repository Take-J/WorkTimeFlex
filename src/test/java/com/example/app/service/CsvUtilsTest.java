package com.example.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.app.model.Attendance;
import com.example.app.model.DailyAttendanceSummary;

class CsvUtilsTest {

	@Test
	void escapeCsv_preventsFormulaInjectionAndEscapesSpecialChars() {
		assertEquals("", CsvUtils.escapeCsv(null));
		assertEquals("EMP001", CsvUtils.escapeCsv("EMP001"));
		assertEquals("\"'=cmd|' /C calc'!A0\"", CsvUtils.escapeCsv("=cmd|' /C calc'!A0"));
		assertEquals("\"'+SUM(A1:A2)\"", CsvUtils.escapeCsv("+SUM(A1:A2)"));
		assertEquals("\"'-1+1\"", CsvUtils.escapeCsv("-1+1"));
		assertEquals("\"'@SUM(1,2)\"", CsvUtils.escapeCsv("@SUM(1,2)"));
		assertEquals("\"山田, \"\"太郎\"\"\"", CsvUtils.escapeCsv("山田, \"太郎\""));
	}

	@Test
	void writeDailySummaryCsv_writesBomAndSanitizedColumns() {
		DailyAttendanceSummary row = new DailyAttendanceSummary();
		row.setEmployeeCode("EMP001");
		row.setUsername("=EvilName");
		row.setWorkDate(LocalDate.of(2026, 11, 20));
		row.setStatus(Attendance.Status.LEFT);
		row.setClockInTime(LocalDateTime.of(2026, 11, 20, 9, 0));
		row.setClockOutTime(LocalDateTime.of(2026, 11, 20, 18, 0));
		row.setTotalBreakMinutes(60);
		row.setWorkMinutes(480);

		StringWriter sw = new StringWriter();
		CsvUtils.writeDailySummaryCsv(new PrintWriter(sw), List.of(row), true);

		String csv = sw.toString();
		assertTrue(csv.startsWith("\ufeff社員番号,氏名,日付"));
		assertTrue(csv.contains("EMP001,\"'=EvilName\",2026-11-20,LEFT"));
	}
}

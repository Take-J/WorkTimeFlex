package com.example.app.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.app.mapper.AttendanceMapper;
import com.example.app.mapper.RoleMapper;
import com.example.app.mapper.UserMapper;
import com.example.app.model.Attendance;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

	@Mock
	private AttendanceMapper attendanceMapper;
	@Mock
	private RoleMapper roleMapper;
	@Mock
	private UserMapper userMapper;

	private AttendanceService attendanceService;

	@BeforeEach
	void setUp() {
		attendanceService = new AttendanceService(attendanceMapper, roleMapper, userMapper);
	}

	@Test
	void clockIn_throwsWhenAlreadyWorkingToday() {
		LocalDate today = LocalDate.now();
		Attendance active = new Attendance();
		active.setStatus(Attendance.Status.WORKING);
		when(attendanceMapper.findByUserIdAndWorkDate(1L, today)).thenReturn(Optional.of(active));

		assertThrows(IllegalStateException.class, () -> attendanceService.clockIn(1L));
	}

	@Test
	void clockOut_calculatesWorkMinutesForTodaySession() {
		LocalDate today = LocalDate.now();
		Attendance todayActive = new Attendance();
		todayActive.setId(99L);
		todayActive.setUserId(1L);
		todayActive.setWorkDate(today);
		todayActive.setClockInTime(LocalDateTime.now().minusHours(9));
		todayActive.setTotalBreakMinutes(60);
		todayActive.setStatus(Attendance.Status.WORKING);

		when(attendanceMapper.findByUserIdAndWorkDate(1L, today)).thenReturn(Optional.of(todayActive));

		Attendance result = attendanceService.clockOut(1L);

		assertEquals(Attendance.Status.LEFT, result.getStatus());
		assertNotNull(result.getClockOutTime());
		assertTrue(result.getWorkMinutes() >= 479 && result.getWorkMinutes() <= 481);
		verify(attendanceMapper).update(todayActive);
	}

	@Test
	void getTodayAttendances_queriesOnlyToday() {
		LocalDate today = LocalDate.now();
		Attendance rec = new Attendance();
		rec.setWorkDate(today);
		when(attendanceMapper.findByUserIdAndWorkDateBetween(1L, today, today)).thenReturn(List.of(rec));

		List<Attendance> result = attendanceService.getTodayAttendances(1L);

		assertEquals(1, result.size());
		verify(attendanceMapper).findByUserIdAndWorkDateBetween(1L, today, today);
	}

	@Test
	void getDailySummaries_aggregatesMultipleSessionsPerDay() {
		LocalDate day = LocalDate.of(2026, 11, 2);

		Attendance s1 = new Attendance();
		s1.setUserId(1L);
		s1.setWorkDate(day);
		s1.setClockInTime(day.atTime(9, 0));
		s1.setClockOutTime(day.atTime(12, 0));
		s1.setTotalBreakMinutes(0);
		s1.setWorkMinutes(180);
		s1.setStatus(Attendance.Status.LEFT);

		Attendance s2 = new Attendance();
		s2.setUserId(1L);
		s2.setWorkDate(day);
		s2.setClockInTime(day.atTime(14, 0));
		s2.setClockOutTime(day.atTime(19, 0));
		s2.setTotalBreakMinutes(30);
		s2.setWorkMinutes(270);
		s2.setStatus(Attendance.Status.LEFT);

		when(attendanceMapper.findByUserIdAndWorkDateBetween(1L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)))
				.thenReturn(List.of(s1, s2));

		List<DailyAttendanceSummary> summaries = attendanceService.getDailySummaries(1L, YearMonth.of(2026, 11));

		assertEquals(1, summaries.size());
		DailyAttendanceSummary summary = summaries.get(0);
		assertEquals(day.atTime(9, 0), summary.getClockInTime());
		assertEquals(day.atTime(19, 0), summary.getClockOutTime());
		assertEquals(30, summary.getTotalBreakMinutes());
		assertEquals(450, summary.getWorkMinutes());
		assertEquals(Attendance.Status.LEFT, summary.getStatus());
	}

	@Test
	void calculatePrescribedMinutes_countsWeekdaysInMonth() {
		// 2026年11月は30日間で、平日（月〜金）は21日 -> 21 * 8 * 60 = 10080分
		int minutes = attendanceService.calculatePrescribedMinutes(YearMonth.of(2026, 11));
		assertEquals(21 * 8 * 60, minutes);
	}

	@Test
	void updateDailyAttendance_rejectsUnauthorizedUserAndLongNote() {
		User staff = new User();
		staff.setId(1L);
		staff.setRoleId(1L);
		when(roleMapper.findRoleLevelById(1L)).thenReturn(Optional.of(2));

		assertThrows(SecurityException.class, () -> attendanceService.updateDailyAttendance(
				staff, 2L, LocalDate.of(2026, 11, 2), "09:00", "18:00", 60, Attendance.Status.LEFT, "ok"));

		User chief = new User();
		chief.setId(2L);
		chief.setRoleId(3L);
		when(roleMapper.findRoleLevelById(3L)).thenReturn(Optional.of(6));

		String longNote = "a".repeat(256);
		assertThrows(IllegalArgumentException.class, () -> attendanceService.updateDailyAttendance(
				chief, 2L, LocalDate.of(2026, 11, 2), "09:00", "18:00", 60, Attendance.Status.LEFT, longNote));
	}

	@Test
	void updateDailyAttendance_consolidatesExistingRecords() {
		User chief = new User();
		chief.setId(2L);
		chief.setRoleId(3L);
		when(roleMapper.findRoleLevelById(3L)).thenReturn(Optional.of(6));

		LocalDate targetDate = LocalDate.of(2026, 11, 10);
		Attendance first = new Attendance();
		first.setId(10L);
		Attendance second = new Attendance();
		second.setId(11L);

		when(attendanceMapper.findByUserIdAndWorkDateBetween(5L, targetDate, targetDate))
				.thenReturn(List.of(first, second));

		attendanceService.updateDailyAttendance(
				chief, 5L, targetDate, "09:00", "18:00", 60, Attendance.Status.LEFT, "修正済");

		verify(attendanceMapper).updateByAdmin(any(Attendance.class));
		verify(attendanceMapper).deleteById(11L);
		assertEquals(480, first.getWorkMinutes());
	}
}

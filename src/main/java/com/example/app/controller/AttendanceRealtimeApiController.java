package com.example.app.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.app.mapper.UserMapper;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;
import com.example.app.service.AttendanceService;

@RestController
public class AttendanceRealtimeApiController {

	private final AttendanceService attendanceService;
	private final UserMapper userMapper;

	public AttendanceRealtimeApiController(AttendanceService attendanceService, UserMapper userMapper) {
		this.attendanceService = attendanceService;
		this.userMapper = userMapper;
	}

	@GetMapping("/api/attendance/realtime-status")
	public ResponseEntity<?> getRealtimeStatus(HttpSession session) {
		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
		}

		LocalDate today = LocalDate.now();
		YearMonth currentYM = YearMonth.from(today);

		// 1. 自分の本日の集計（勤務時間・休憩時間・ステータス）
		List<DailyAttendanceSummary> mySummaries = attendanceService.getDailySummaries(loginUser.getId(), currentYM);
		DailyAttendanceSummary myToday = mySummaries.stream()
				.filter(s -> today.equals(s.getWorkDate()))
				.findFirst()
				.orElse(null);

		Map<String, Object> selfInfo = new HashMap<>();
		if (myToday != null) {
			selfInfo.put("status", myToday.getStatus() != null ? myToday.getStatus().name() : "BEFORE_WORK");
			selfInfo.put("workMinutes", myToday.getWorkMinutes());
			selfInfo.put("totalBreakMinutes", myToday.getTotalBreakMinutes());
			selfInfo.put("clockInTime", myToday.getClockInTime() != null ? myToday.getClockInTime().toString() : null);
		} else {
			selfInfo.put("status", "BEFORE_WORK");
			selfInfo.put("workMinutes", 0);
			selfInfo.put("totalBreakMinutes", 0);
			selfInfo.put("clockInTime", null);
		}

		// 2. 同じチーム（teamId一致）のメンバー全員の現在ステータスのみを取得
		Long myTeamId = loginUser.getTeamId();
		List<User> allUsers = userMapper.findAll();
		List<DailyAttendanceSummary> allTodaySummaries = attendanceService.getAllDailySummaries(currentYM);

		Map<Long, String> todayStatusByUserId = new HashMap<>();
		for (DailyAttendanceSummary s : allTodaySummaries) {
			if (today.equals(s.getWorkDate()) && s.getUserId() != null) {
				String st = (s.getStatus() != null) ? s.getStatus().name() : "BEFORE_WORK";
				todayStatusByUserId.put(s.getUserId(), st);
			}
		}

		List<Object> teamMembers = new ArrayList<>();
		for (User u : allUsers) {
			if (Boolean.FALSE.equals(u.getIsActive())) {
				continue;
			}
			boolean sameTeam = (myTeamId != null)
					? Objects.equals(myTeamId, u.getTeamId())
					: (u.getTeamId() == null);
			if (!sameTeam) {
				continue;
			}

			Map<String, Object> member = new HashMap<>();
			member.put("username", u.getUsername());
			member.put("status", todayStatusByUserId.getOrDefault(u.getId(), "BEFORE_WORK"));
			teamMembers.add(member);
		}

		Map<String, Object> body = new HashMap<>();
		body.put("serverTime", LocalDateTime.now().toString());
		body.put("self", selfInfo);
		body.put("teamMembers", teamMembers);

		return ResponseEntity.ok(body);
	}
}
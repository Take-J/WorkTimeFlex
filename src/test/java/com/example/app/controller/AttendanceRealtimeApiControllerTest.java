package com.example.app.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpSession;

import com.example.app.mapper.UserMapper;
import com.example.app.model.Attendance;
import com.example.app.model.User;
import com.example.app.service.AttendanceService;

@ExtendWith(MockitoExtension.class)
class AttendanceRealtimeApiControllerTest {

	@Mock
	private AttendanceService attendanceService;
	@Mock
	private UserMapper userMapper;

	private AttendanceRealtimeApiController controller;

	@BeforeEach
	void setUp() {
		controller = new AttendanceRealtimeApiController(attendanceService, userMapper);
	}

	@Test
	@SuppressWarnings("unchecked")
	void getRealtimeStatus_sumsOnlyCompletedTodaySessions() {
		User user = new User();
		user.setId(4L);
		user.setTeamId(1L);

		MockHttpSession session = new MockHttpSession();
		session.setAttribute("loginUser", user);

		LocalDate today = LocalDate.now();
		Attendance completedMorning = new Attendance();
		completedMorning.setId(10L);
		completedMorning.setStatus(Attendance.Status.LEFT);
		completedMorning.setWorkMinutes(120);
		completedMorning.setTotalBreakMinutes(0);

		Attendance activeAfternoon = new Attendance();
		activeAfternoon.setId(11L);
		activeAfternoon.setStatus(Attendance.Status.WORKING);
		activeAfternoon.setClockInTime(LocalDateTime.now().minusMinutes(30));
		activeAfternoon.setWorkMinutes(0);
		activeAfternoon.setTotalBreakMinutes(15);

		when(attendanceService.getTodayAttendances(4L)).thenReturn(List.of(completedMorning, activeAfternoon));
		when(userMapper.findActiveByTeamId(1L)).thenReturn(List.of());
		when(attendanceService.getTodayStatusByUserId(today)).thenReturn(Map.of());

		ResponseEntity<?> response = controller.getRealtimeStatus(session);
		Map<String, Object> body = (Map<String, Object>) response.getBody();
		Map<String, Object> self = (Map<String, Object>) body.get("self");

		assertEquals("WORKING", self.get("status"));
		assertEquals(120, self.get("workMinutes"));
		assertEquals(15, self.get("totalBreakMinutes"));
	}
}

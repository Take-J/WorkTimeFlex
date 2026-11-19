package com.example.app.controller;

import java.util.Optional;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.app.model.Attendance;
import com.example.app.model.User;
import com.example.app.service.AttendanceService;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceApiController {

	private final AttendanceService attendanceService;

	public AttendanceApiController(AttendanceService attendanceService) {
		this.attendanceService = attendanceService;
	}

	// 1. 本日の勤怠ステータスを取得するAPI
	@GetMapping("/status")
	public ResponseEntity<?> getTodayStatus(HttpSession session) {
		// セッションからログインユーザー情報を取得
		User loginUser = (User) session.getAttribute("loginUser");
		if (loginUser == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("セッションが切れています。再度ログインしてください。");
		}

		// ログインユーザーのIDを使って今日の勤怠を取得
		Optional<Attendance> attendanceOpt = attendanceService.getTodayAttendance(loginUser.getId());

		if (attendanceOpt.isPresent()) {
			return ResponseEntity.ok(attendanceOpt.get());
		} else {
			// まだデータがない場合は、未出勤ステータスのデフォルトオブジェクトを返す
			Attendance defaultAttendance = new Attendance();
			defaultAttendance.setStatus(Attendance.Status.BEFORE_WORK);
			return ResponseEntity.ok(defaultAttendance);
		}
	}

	// 2. 出勤打刻API
	@PostMapping("/clock-in")
	public ResponseEntity<?> clockIn(HttpSession session) {
		try {
			User loginUser = (User) session.getAttribute("loginUser");
			if (loginUser == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("ログインしていません。");
			}

			Attendance attendance = attendanceService.clockIn(loginUser.getId());
			return ResponseEntity.ok(attendance);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	// 3. 退勤打刻API
	@PostMapping("/clock-out")
	public ResponseEntity<?> clockOut(HttpSession session) {
		try {
			User loginUser = (User) session.getAttribute("loginUser");
			if (loginUser == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("ログインしていません。");
			}

			Attendance attendance = attendanceService.clockOut(loginUser.getId());
			return ResponseEntity.ok(attendance);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	// 4. 休憩開始API
	@PostMapping("/break-in")
	public ResponseEntity<?> breakIn(HttpSession session) {
		try {
			User loginUser = (User) session.getAttribute("loginUser");
			if (loginUser == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("ログインしていません。");
			}

			Attendance attendance = attendanceService.breakIn(loginUser.getId());
			return ResponseEntity.ok(attendance);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	// 5. 休憩終了API
	@PostMapping("/break-out")
	public ResponseEntity<?> breakOut(HttpSession session) {
		try {
			User loginUser = (User) session.getAttribute("loginUser");
			if (loginUser == null) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("ログインしていません。");
			}

			Attendance attendance = attendanceService.breakOut(loginUser.getId());
			return ResponseEntity.ok(attendance);
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}
}
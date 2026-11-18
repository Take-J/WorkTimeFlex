package com.example.app.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.mapper.AttendanceMapper;
import com.example.app.model.Attendance;

@Service
public class AttendanceService {

	private final AttendanceMapper attendanceMapper;

	public AttendanceService(AttendanceMapper attendanceMapper) {
		this.attendanceMapper = attendanceMapper;
	}

	/**
	 * 出勤打刻処理
	 */
	@Transactional
	public Attendance clockIn(Long userId) {
		LocalDate today = LocalDate.now();

		Attendance attendance = attendanceMapper.findByUserIdAndWorkDate(userId, today)
				.orElseGet(() -> {
					Attendance newAtt = new Attendance();
					newAtt.setUserId(userId);
					newAtt.setWorkDate(today);
					return newAtt;
				});

		if (attendance.getStatus() == Attendance.Status.WORKING) {
			throw new IllegalStateException("すでに出勤中です。");
		}

		LocalDateTime now = LocalDateTime.now();
		attendance.setClockInTime(now);
		attendance.setStatus(Attendance.Status.WORKING);

		if (attendance.getId() == null) {
			attendanceMapper.insert(attendance);
		} else {
			attendanceMapper.update(attendance);
		}

		return attendance;
	}

	/**
	 * 退勤打刻 ＆ 実労働時間の算出処理
	 */
	@Transactional
	public Attendance clockOut(Long userId) {
		LocalDate today = LocalDate.now();
		Attendance attendance = attendanceMapper.findByUserIdAndWorkDate(userId, today)
				.orElseThrow(() -> new IllegalStateException("本日の出勤データが見つかりません。"));

		if (attendance.getStatus() != Attendance.Status.WORKING
				&& attendance.getStatus() != Attendance.Status.BREAKING) {
			throw new IllegalStateException("現在出勤中ではありません。");
		}

		LocalDateTime now = LocalDateTime.now();
		attendance.setClockOutTime(now);
		attendance.setStatus(Attendance.Status.LEFT);

		// 実労働時間（分）の計算： (退勤時刻 - 出勤時刻) - 休憩合計時間
		Duration duration = Duration.between(attendance.getClockInTime(), now);
		long totalMinutes = duration.toMinutes();
		long netWorkMinutes = totalMinutes - attendance.getTotalBreakMinutes();

		attendance.setWorkMinutes((int) Math.max(0, netWorkMinutes));

		attendanceMapper.update(attendance);
		return attendance;
	}

	@Transactional
	public Attendance breakIn(Long userId) {
		LocalDate today = LocalDate.now();
		Attendance attendance = attendanceMapper.findTodayByUserId(userId, today)
				.orElseThrow(() -> new IllegalStateException("本日の出勤データが見つかりません。"));

		attendance.setBreakStartTime(LocalDateTime.now());
		attendance.setStatus(Attendance.Status.BREAKING);
		attendanceMapper.updateBreakIn(attendance);
		return attendance;
	}

	@Transactional
	public Attendance breakOut(Long userId) {
		LocalDate today = LocalDate.now();
		Attendance attendance = attendanceMapper.findTodayByUserId(userId, today)
				.orElseThrow(() -> new IllegalStateException("本日の出勤データが見つかりません。"));

		// 休憩時間の計算（例：現在時刻 - 休憩開始時刻）
		long breakMinutes = java.time.Duration.between(attendance.getBreakStartTime(), LocalDateTime.now()).toMinutes();
		int totalBreak = attendance.getTotalBreakMinutes() + (int) breakMinutes;

		attendance.setTotalBreakMinutes(totalBreak);
		attendance.setBreakStartTime(null); // 休憩が終わったのでリセット
		attendance.setStatus(Attendance.Status.WORKING); // 休憩終了時は WORKING に戻す！

		attendanceMapper.updateBreakOut(attendance);
		return attendance;
	}

	public Optional<Attendance> getTodayAttendance(Long userId) {
		LocalDate today = LocalDate.now();
		return attendanceMapper.findTodayByUserId(userId, today);
	}
}
package com.example.app.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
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
	 * 出勤打刻処理（1日複数セッション対応：退勤済みなら新規レコードをINSERT）
	 */
	@Transactional
	public Attendance clockIn(Long userId) {
		LocalDate today = LocalDate.now();
		LocalDateTime now = LocalDateTime.now();

		Attendance latest = attendanceMapper.findByUserIdAndWorkDate(userId, today)
				.orElse(null);

		if (latest != null) {
			if (latest.getStatus() == Attendance.Status.WORKING) {
				throw new IllegalStateException("すでに出勤中です。");
			}
			if (latest.getStatus() == Attendance.Status.BREAKING) {
				throw new IllegalStateException("休憩中です。休憩を終了してから出勤操作を行ってください。");
			}
		}

		// 新規レコードとして作成（latest が null でも LEFT でも必ず新規INSERT）
		Attendance newAtt = new Attendance();
		newAtt.setUserId(userId);
		newAtt.setWorkDate(today);
		newAtt.setClockInTime(now);
		newAtt.setTotalBreakMinutes(0);
		newAtt.setWorkMinutes(0);
		newAtt.setStatus(Attendance.Status.WORKING);

		attendanceMapper.insert(newAtt);
		return newAtt;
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

	/**
	 * 指定年月の勤怠一覧を取得
	 */
	public List<Attendance> getMonthlyAttendances(Long userId, YearMonth yearMonth) {
		LocalDate startDate = yearMonth.atDay(1);
		LocalDate endDate = yearMonth.atEndOfMonth();
		return attendanceMapper.findByUserIdAndWorkDateBetween(userId, startDate, endDate);
	}
}
package com.example.app.service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.mapper.AttendanceMapper;
import com.example.app.mapper.RoleMapper;
import com.example.app.mapper.UserMapper;
import com.example.app.model.Attendance;
import com.example.app.model.DailyAttendanceSummary;
import com.example.app.model.User;

@Service
public class AttendanceService {
	private final AttendanceMapper attendanceMapper;
	private final RoleMapper roleMapper;
	private final UserMapper userMapper;

	public AttendanceService(
			AttendanceMapper attendanceMapper,
			RoleMapper roleMapper,
			UserMapper userMapper) {
		this.attendanceMapper = attendanceMapper;
		this.roleMapper = roleMapper;
		this.userMapper = userMapper;
	}

	/**
	 * 出勤打刻処理（1日複数セッション対応：進行中セッションがなければ新規レコードをINSERT）
	 */
	@Transactional
	public Attendance clockIn(Long userId) {
		Optional<Attendance> activeOpt = attendanceMapper.findLatestActiveByUserId(userId);
		if (activeOpt.isPresent()) {
			Attendance active = activeOpt.get();
			if (active.getStatus() == Attendance.Status.WORKING) {
				throw new IllegalStateException("すでに出勤中です。");
			}
			if (active.getStatus() == Attendance.Status.BREAKING) {
				throw new IllegalStateException("休憩中です。休憩を終了してから操作してください。");
			}
		}

		LocalDate today = LocalDate.now();
		LocalDateTime now = LocalDateTime.now();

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
	 * 退勤打刻 ＆ 実労働時間の算出処理（日跨ぎの進行中セッションにも対応）
	 */
	@Transactional
	public Attendance clockOut(Long userId) {
		Attendance attendance = attendanceMapper.findLatestActiveByUserId(userId)
				.orElseThrow(() -> new IllegalStateException("現在出勤中ではありません。"));

		LocalDateTime now = LocalDateTime.now();
		if (attendance.getStatus() == Attendance.Status.BREAKING && attendance.getBreakStartTime() != null) {
			long ongoingBreak = Math.max(0, Duration.between(attendance.getBreakStartTime(), now).toMinutes());
			attendance.setTotalBreakMinutes(attendance.getTotalBreakMinutes() + (int) ongoingBreak);
			attendance.setBreakStartTime(null);
		}

		attendance.setClockOutTime(now);
		attendance.setStatus(Attendance.Status.LEFT);

		long totalMinutes = attendance.getClockInTime() != null
				? Math.max(0, Duration.between(attendance.getClockInTime(), now).toMinutes())
				: 0;
		long netWorkMinutes = totalMinutes - attendance.getTotalBreakMinutes();
		attendance.setWorkMinutes((int) Math.max(0, netWorkMinutes));

		attendanceMapper.update(attendance);
		return attendance;
	}

	/**
	 * 休憩開始打刻（日跨ぎの進行中セッションにも対応）
	 */
	@Transactional
	public Attendance breakIn(Long userId) {
		Attendance attendance = attendanceMapper.findLatestActiveByUserId(userId)
				.orElseThrow(() -> new IllegalStateException("本日の出勤データが見つかりません。"));

		if (attendance.getStatus() != Attendance.Status.WORKING) {
			throw new IllegalStateException("出勤中のみ休憩を開始できます。");
		}

		attendance.setBreakStartTime(LocalDateTime.now());
		attendance.setStatus(Attendance.Status.BREAKING);
		attendanceMapper.updateBreakIn(attendance);
		return attendance;
	}

	/**
	 * 休憩終了打刻（日跨ぎの進行中セッションにも対応）
	 */
	@Transactional
	public Attendance breakOut(Long userId) {
		Attendance attendance = attendanceMapper.findLatestActiveByUserId(userId)
				.orElseThrow(() -> new IllegalStateException("本日の出勤データが見つかりません。"));

		if (attendance.getStatus() != Attendance.Status.BREAKING || attendance.getBreakStartTime() == null) {
			throw new IllegalStateException("現在休憩中ではありません。");
		}

		long breakMinutes = Math.max(0, Duration.between(attendance.getBreakStartTime(), LocalDateTime.now()).toMinutes());
		int totalBreak = attendance.getTotalBreakMinutes() + (int) breakMinutes;

		attendance.setTotalBreakMinutes(totalBreak);
		attendance.setBreakStartTime(null);
		attendance.setStatus(Attendance.Status.WORKING);

		attendanceMapper.updateBreakOut(attendance);
		return attendance;
	}

	/**
	 * 指定年月の平日（月〜金）ベースの所定労働時間（分）を算出
	 */
	public int calculatePrescribedMinutes(YearMonth targetYM) {
		int weekdays = 0;
		for (int day = 1; day <= targetYM.lengthOfMonth(); day++) {
			DayOfWeek dow = targetYM.atDay(day).getDayOfWeek();
			if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
				weekdays++;
			}
		}
		return weekdays * 8 * 60;
	}

	/**
	 * yyyy-MM 文字列を安全にパース（不正値・空文字の場合は当月を返す）
	 */
	public YearMonth parseYearMonthOrCurrent(String yearMonthStr) {
		if (yearMonthStr == null || yearMonthStr.isBlank()) {
			return YearMonth.now();
		}
		try {
			return YearMonth.parse(yearMonthStr);
		} catch (DateTimeParseException e) {
			return YearMonth.now();
		}
	}

	/**
	 * 本日または進行中の最新勤怠ステータスを取得
	 */
	public Optional<Attendance> getTodayAttendance(Long userId) {
		Optional<Attendance> activeOpt = attendanceMapper.findLatestActiveByUserId(userId);
		if (activeOpt.isPresent()) {
			return activeOpt;
		}
		return attendanceMapper.findTodayByUserId(userId, LocalDate.now());
	}

	/**
	 * 本日の全勤怠セッションを取得（1日複数出勤・中抜け対応）
	 */
	public List<Attendance> getTodayAttendances(Long userId) {
		LocalDate today = LocalDate.now();
		List<Attendance> todayRecords = attendanceMapper.findByUserIdAndWorkDateBetween(userId, today, today);
		Optional<Attendance> activeOpt = attendanceMapper.findLatestActiveByUserId(userId);
		if (activeOpt.isPresent()) {
			Attendance active = activeOpt.get();
			boolean alreadyIncluded = todayRecords.stream()
					.anyMatch(a -> Objects.equals(a.getId(), active.getId()));
			if (!alreadyIncluded) {
				List<Attendance> combined = new ArrayList<>(todayRecords);
				combined.add(active);
				return combined;
			}
		}
		return todayRecords;
	}

	/**
	 * 指定日の全ユーザー最新ステータスをマップで取得（リアルタイム状況 API 用）
	 */
	public Map<Long, String> getTodayStatusByUserId(LocalDate date) {
		List<Attendance> records = attendanceMapper.findByWorkDate(date);
		Map<Long, String> statusMap = new HashMap<>();
		for (Attendance a : records) {
			if (a.getUserId() != null) {
				String st = (a.getStatus() != null) ? a.getStatus().name() : Attendance.Status.BEFORE_WORK.name();
				statusMap.put(a.getUserId(), st);
			}
		}
		return statusMap;
	}

	public List<Attendance> getMonthlyAttendances(Long userId, YearMonth yearMonth) {
		LocalDate startDate = yearMonth.atDay(1);
		LocalDate endDate = yearMonth.atEndOfMonth();
		return attendanceMapper.findByUserIdAndWorkDateBetween(userId, startDate, endDate);
	}

	public List<DailyAttendanceSummary> getDailySummaries(Long userId, YearMonth targetYM) {
		List<Attendance> rawList = getMonthlyAttendances(userId, targetYM);

		Map<LocalDate, List<Attendance>> groupedByDate = rawList.stream()
				.collect(Collectors.groupingBy(
						Attendance::getWorkDate,
						TreeMap::new,
						Collectors.toList()));

		List<DailyAttendanceSummary> summaries = new ArrayList<>();
		for (Map.Entry<LocalDate, List<Attendance>> entry : groupedByDate.entrySet()) {
			summaries.add(aggregateDayRecords(entry.getKey(), null, entry.getValue()));
		}
		return summaries;
	}

	public int getRoleLevel(User user) {
		if (user == null || user.getRoleId() == null) {
			return 0;
		}
		return roleMapper.findRoleLevelById(user.getRoleId()).orElse(0);
	}

	public boolean canViewAllAttendances(int roleLevel) {
		return roleLevel == 5 || roleLevel >= 8;
	}

	public boolean canEditAttendance(int roleLevel) {
		return roleLevel >= 6;
	}

	public boolean canExportCsv(int roleLevel) {
		return roleLevel >= 6;
	}

	public boolean canManageAttendance(int roleLevel) {
		return canViewAllAttendances(roleLevel) || canEditAttendance(roleLevel);
	}

	public List<Attendance> getAllMonthlyAttendances(YearMonth yearMonth) {
		LocalDate startDate = yearMonth.atDay(1);
		LocalDate endDate = yearMonth.atEndOfMonth();
		return attendanceMapper.findAllByWorkDateBetween(startDate, endDate);
	}

	public List<DailyAttendanceSummary> getAllDailySummaries(YearMonth targetYM) {
		List<Attendance> rawList = getAllMonthlyAttendances(targetYM);

		Map<Long, User> userMap = userMapper.findAll().stream()
				.collect(Collectors.toMap(User::getId, u -> u));

		record UserDateKey(LocalDate workDate, Long userId) implements Comparable<UserDateKey> {
			@Override
			public int compareTo(UserDateKey other) {
				int dateCmp = this.workDate.compareTo(other.workDate);
				if (dateCmp != 0) {
					return dateCmp;
				}
				return Long.compare(this.userId, other.userId);
			}
		}

		Map<UserDateKey, List<Attendance>> grouped = rawList.stream()
				.collect(Collectors.groupingBy(
						a -> new UserDateKey(a.getWorkDate(), a.getUserId()),
						TreeMap::new,
						Collectors.toList()));

		List<DailyAttendanceSummary> summaries = new ArrayList<>();
		for (Map.Entry<UserDateKey, List<Attendance>> entry : grouped.entrySet()) {
			UserDateKey key = entry.getKey();
			User user = userMap.get(key.userId());
			DailyAttendanceSummary summary = aggregateDayRecords(key.workDate(), user, entry.getValue());
			summary.setUserId(key.userId());
			summaries.add(summary);
		}
		return summaries;
	}

	private DailyAttendanceSummary aggregateDayRecords(
			LocalDate workDate,
			User user,
			List<Attendance> dayRecords) {
		DailyAttendanceSummary summary = new DailyAttendanceSummary();
		summary.setWorkDate(workDate);
		if (user != null) {
			summary.setUserId(user.getId());
			summary.setEmployeeCode(user.getEmployeeCode());
			summary.setUsername(user.getUsername());
		} else if (!dayRecords.isEmpty()) {
			summary.setEmployeeCode("");
			summary.setUsername("不明");
		}

		LocalDateTime earliestIn = dayRecords.stream()
				.map(Attendance::getClockInTime)
				.filter(Objects::nonNull)
				.min(LocalDateTime::compareTo)
				.orElse(null);

		LocalDateTime latestOut = dayRecords.stream()
				.map(Attendance::getClockOutTime)
				.filter(Objects::nonNull)
				.max(LocalDateTime::compareTo)
				.orElse(null);

		int breakSum = dayRecords.stream()
				.mapToInt(Attendance::getTotalBreakMinutes)
				.sum();
		int workSum = dayRecords.stream()
				.mapToInt(Attendance::getWorkMinutes)
				.sum();

		Attendance lastRecord = dayRecords.get(dayRecords.size() - 1);
		summary.setClockInTime(earliestIn);
		summary.setClockOutTime(latestOut);
		summary.setTotalBreakMinutes(breakSum);
		summary.setWorkMinutes(workSum);
		summary.setStatus(lastRecord.getStatus());
		return summary;
	}

	@Transactional
	public void updateDailyAttendance(
			User actor,
			Long targetUserId,
			LocalDate workDate,
			String clockInStr,
			String clockOutStr,
			int totalBreakMinutes,
			Attendance.Status status,
			String note) {

		int actorLevel = getRoleLevel(actor);
		if (!canEditAttendance(actorLevel)) {
			throw new SecurityException("勤怠を修正する権限がありません。");
		}
		if (targetUserId == null || workDate == null) {
			throw new IllegalArgumentException("対象ユーザーと対象日は必須です。");
		}
		if (totalBreakMinutes < 0) {
			throw new IllegalArgumentException("休憩合計時間は0分以上で入力してください。");
		}
		if (note != null && note.length() > 255) {
			throw new IllegalArgumentException("修正理由・メモは255文字以内で入力してください。");
		}

		LocalDateTime clockInTime = (clockInStr != null && !clockInStr.isBlank())
				? workDate.atTime(LocalTime.parse(clockInStr))
				: null;

		LocalDateTime clockOutTime = (clockOutStr != null && !clockOutStr.isBlank())
				? workDate.atTime(LocalTime.parse(clockOutStr))
				: null;

		if (clockInTime != null && clockOutTime != null && clockOutTime.isBefore(clockInTime)) {
			throw new IllegalArgumentException("退勤時刻は出勤時刻より後に設定してください。");
		}

		int calculatedWorkMinutes = 0;
		if (clockInTime != null && clockOutTime != null) {
			long totalMinutes = Duration.between(clockInTime, clockOutTime).toMinutes();
			calculatedWorkMinutes = (int) Math.max(0, totalMinutes - totalBreakMinutes);
		}

		Attendance.Status effectiveStatus = (status != null)
				? status
				: (clockOutTime != null ? Attendance.Status.LEFT : Attendance.Status.WORKING);

		validateStatusAndTimes(effectiveStatus, clockInTime, clockOutTime);

		List<Attendance> dayRecords = attendanceMapper.findByUserIdAndWorkDateBetween(targetUserId, workDate, workDate);

		if (dayRecords.isEmpty()) {
			Attendance newAtt = new Attendance();
			newAtt.setUserId(targetUserId);
			newAtt.setWorkDate(workDate);
			newAtt.setClockInTime(clockInTime);
			newAtt.setClockOutTime(clockOutTime);
			newAtt.setBreakStartTime(null);
			newAtt.setTotalBreakMinutes(totalBreakMinutes);
			newAtt.setWorkMinutes(calculatedWorkMinutes);
			newAtt.setStatus(effectiveStatus);
			attendanceMapper.insert(newAtt);

			if (newAtt.getId() != null) {
				newAtt.setNote(note);
				attendanceMapper.updateByAdmin(newAtt);
			}
		} else {
			Attendance primary = dayRecords.get(0);
			primary.setClockInTime(clockInTime);
			primary.setClockOutTime(clockOutTime);
			primary.setBreakStartTime(null);
			primary.setTotalBreakMinutes(totalBreakMinutes);
			primary.setWorkMinutes(calculatedWorkMinutes);
			primary.setStatus(effectiveStatus);
			primary.setNote(note);
			attendanceMapper.updateByAdmin(primary);

			for (int i = 1; i < dayRecords.size(); i++) {
				attendanceMapper.deleteById(dayRecords.get(i).getId());
			}
		}
	}

	/**
	 * ステータスと出退勤時刻の整合性を検証
	 */
	public void validateStatusAndTimes(
			Attendance.Status status,
			LocalDateTime clockIn,
			LocalDateTime clockOut) {
		if (status == Attendance.Status.LEFT && clockOut == null) {
			throw new IllegalArgumentException("ステータスがLEFT（退勤済）の場合は退勤時刻を入力してください。");
		}
		if ((status == Attendance.Status.WORKING || status == Attendance.Status.BREAKING) && clockOut != null) {
			throw new IllegalArgumentException("出勤中・休憩中のステータスでは退勤時刻を入力できません。");
		}
		if (status == Attendance.Status.BEFORE_WORK && (clockIn != null || clockOut != null)) {
			throw new IllegalArgumentException("未出勤（BEFORE_WORK）のステータスでは出勤・退勤時刻を入力できません。");
		}
	}
}

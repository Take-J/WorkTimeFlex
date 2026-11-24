package com.example.app.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.app.model.Attendance;

@Mapper
public interface AttendanceMapper {

	// ユーザーIDと日付で当日の勤怠を取得
	Optional<Attendance> findByUserIdAndWorkDate(
			@Param("userId") Long userId,
			@Param("workDate") LocalDate workDate);

	// 出勤データの新規登録
	void insert(Attendance attendance);

	// 勤怠データの更新（退勤など）
	void update(Attendance attendance);

	// 休憩開始時の更新（break_start_time と status を更新）
	int updateBreakIn(Attendance attendance);

	// 休憩終了時の更新（total_break_minutes, break_start_time(NULL), status を更新）
	int updateBreakOut(Attendance attendance);

	// 本日の勤怠データを取得するメソッド
	Optional<Attendance> findTodayByUserId(@Param("userId") Long userId, @Param("today") LocalDate today);

	// 特定のユーザーの月間勤怠リストを取得
	List<Attendance> findByUserIdAndWorkDateBetween(
			@Param("userId") Long userId,
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	// 全ユーザーの指定期間勤怠を取得
	List<Attendance> findAllByWorkDateBetween(
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	// 管理者による勤怠データ修正
	int updateByAdmin(Attendance attendance);

	// ID指定での勤怠レコード削除（同日複数レコードの集約整理用）
	int deleteById(@Param("id") Long id);

}

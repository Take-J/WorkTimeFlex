package com.example.app.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.app.model.Attendance;

@Mapper
public interface AttendanceMapper {

	Optional<Attendance> findByUserIdAndWorkDate(
			@Param("userId") Long userId,
			@Param("workDate") LocalDate workDate);

	Optional<Attendance> findLatestActiveByUserId(@Param("userId") Long userId);

	void insert(Attendance attendance);

	void update(Attendance attendance);

	int updateBreakIn(Attendance attendance);

	int updateBreakOut(Attendance attendance);

	Optional<Attendance> findTodayByUserId(@Param("userId") Long userId, @Param("today") LocalDate today);

	List<Attendance> findByWorkDate(@Param("workDate") LocalDate workDate);

	List<Attendance> findByUserIdAndWorkDateBetween(
			@Param("userId") Long userId,
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	List<Attendance> findAllByWorkDateBetween(
			@Param("startDate") LocalDate startDate,
			@Param("endDate") LocalDate endDate);

	int updateByAdmin(Attendance attendance);

	int deleteById(@Param("id") Long id);
}

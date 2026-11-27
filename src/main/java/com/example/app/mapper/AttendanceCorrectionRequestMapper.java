package com.example.app.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.app.model.AttendanceCorrectionRequest;

@Mapper
public interface AttendanceCorrectionRequestMapper {

	int insert(AttendanceCorrectionRequest request);

	Optional<AttendanceCorrectionRequest> findById(@Param("id") Long id);

	List<AttendanceCorrectionRequest> findByUserId(@Param("userId") Long userId);

	List<AttendanceCorrectionRequest> findByUserIdWithLimit(
			@Param("userId") Long userId,
			@Param("limit") Integer limit);

	List<AttendanceCorrectionRequest> findPendingWithUserInfo();

	List<AttendanceCorrectionRequest> findReviewedWithUserInfo(@Param("limit") Integer limit);

	int updateReviewStatus(
			@Param("id") Long id,
			@Param("status") AttendanceCorrectionRequest.RequestStatus status,
			@Param("reviewedBy") Long reviewedBy);

	int rejectOtherPendingByUserAndDate(
			@Param("userId") Long userId,
			@Param("workDate") LocalDate workDate,
			@Param("excludeId") Long excludeId,
			@Param("reviewedBy") Long reviewedBy);
}
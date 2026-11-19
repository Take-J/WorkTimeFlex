package com.example.app.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.app.model.User;

@Mapper
public interface UserMapper {
	Optional<User> findByEmail(@Param("email") String email);

	Optional<User> findAnyByEmail(@Param("email") String email);

	Optional<User> findByEmployeeCode(@Param("employeeCode") String employeeCode);

	List<User> findAll();

	int insert(User user);

	int updateActive(@Param("id") Long id, @Param("isActive") boolean isActive);

}
package com.example.app.mapper;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.app.model.User;

@Mapper
public interface UserMapper {
	Optional<User> findByEmail(@Param("email") String email);
}
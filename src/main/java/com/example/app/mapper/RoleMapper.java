package com.example.app.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.app.model.Role;

@Mapper
public interface RoleMapper {
	Optional<Integer> findRoleLevelById(@Param("roleId") Long roleId);

	List<Role> findAllOrderByLevelDesc();
}
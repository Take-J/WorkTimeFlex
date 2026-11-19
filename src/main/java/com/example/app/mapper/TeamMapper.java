package com.example.app.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;

import com.example.app.model.Team;

@Mapper
public interface TeamMapper {
	Optional<Team> findById(Long id);

	List<Team> findAll();
}
package com.example.app.model;

import java.time.LocalDateTime;
import java.time.LocalTime;

import lombok.Data;

@Data
public class Team {
	private Long id;
	private String teamName;
	private boolean hasCoreTime;
	private LocalTime coreStartTime;
	private LocalTime coreEndTime;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}
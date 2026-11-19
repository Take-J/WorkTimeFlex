package com.example.app.model;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class Role {
	private Long id;
	private String roleName;
	private Integer roleLevel;
	private String description;
	private LocalDateTime createdAt;
}

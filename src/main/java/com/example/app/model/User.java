package com.example.app.model;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class User {
	private Long id;
	private String employeeCode;
	private String username;
	private String email;
	private String password;
	private Long roleId;
	private Long teamId;
	private Boolean isActive;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
}

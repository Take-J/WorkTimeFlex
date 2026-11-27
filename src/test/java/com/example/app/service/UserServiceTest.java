package com.example.app.service;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.app.mapper.RoleMapper;
import com.example.app.mapper.TeamMapper;
import com.example.app.mapper.UserMapper;
import com.example.app.model.Team;
import com.example.app.model.User;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserMapper userMapper;
	@Mock
	private RoleMapper roleMapper;
	@Mock
	private TeamMapper teamMapper;

	private UserService userService;
	private User director;

	@BeforeEach
	void setUp() {
		userService = new UserService(userMapper, roleMapper, teamMapper);
		director = new User();
		director.setId(10L);
		director.setRoleId(4L);
	}

	@Test
	void registerUser_validatesFieldsAndRoleHierarchy() {
		when(roleMapper.findRoleLevelById(4L)).thenReturn(Optional.of(8));
		when(roleMapper.findRoleLevelById(5L)).thenReturn(Optional.of(10));
		when(roleMapper.findRoleLevelById(1L)).thenReturn(Optional.of(2));

		User invalidEmail = new User();
		invalidEmail.setEmployeeCode("EMP099");
		invalidEmail.setUsername("テスト");
		invalidEmail.setEmail("not-an-email");
		invalidEmail.setRoleId(1L);
		assertThrows(IllegalArgumentException.class,
				() -> userService.registerUser(director, invalidEmail, "password123"));

		User shortPassword = new User();
		shortPassword.setEmployeeCode("EMP099");
		shortPassword.setUsername("テスト");
		shortPassword.setEmail("test@example.com");
		shortPassword.setRoleId(1L);
		assertThrows(IllegalArgumentException.class,
				() -> userService.registerUser(director, shortPassword, "short"));

		User escalation = new User();
		escalation.setEmployeeCode("EMP099");
		escalation.setUsername("テスト");
		escalation.setEmail("test@example.com");
		escalation.setRoleId(5L);
		assertThrows(SecurityException.class,
				() -> userService.registerUser(director, escalation, "password123"));

		User valid = new User();
		valid.setEmployeeCode("EMP099");
		valid.setUsername("テスト 太郎");
		valid.setEmail("test@example.com");
		valid.setRoleId(1L);
		valid.setTeamId(1L);

		when(teamMapper.findById(1L)).thenReturn(Optional.of(new Team()));
		when(userMapper.findAnyByEmail("test@example.com")).thenReturn(Optional.empty());
		when(userMapper.findByEmployeeCode("EMP099")).thenReturn(Optional.empty());

		User saved = userService.registerUser(director, valid, "password123");
		assertNull(saved.getPassword());
		verify(userMapper).insert(valid);
	}

	@Test
	void deactivateAndActivateUser_enforcesSelfAndLevelChecks() {
		when(roleMapper.findRoleLevelById(4L)).thenReturn(Optional.of(8));
		when(roleMapper.findRoleLevelById(5L)).thenReturn(Optional.of(10));
		when(roleMapper.findRoleLevelById(1L)).thenReturn(Optional.of(2));

		assertThrows(IllegalStateException.class, () -> userService.deactivateUser(director, 10L));

		User admin = new User();
		admin.setId(4L);
		admin.setRoleId(5L);
		when(userMapper.findAnyById(4L)).thenReturn(Optional.of(admin));
		assertThrows(SecurityException.class, () -> userService.deactivateUser(director, 4L));

		User staff = new User();
		staff.setId(20L);
		staff.setRoleId(1L);
		when(userMapper.findAnyById(20L)).thenReturn(Optional.of(staff));
		when(userMapper.updateActive(20L, true)).thenReturn(1);

		userService.activateUser(director, 20L);
		verify(userMapper).updateActive(20L, true);
	}
}

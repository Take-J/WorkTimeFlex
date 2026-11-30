package com.example.app.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.mapper.RoleMapper;
import com.example.app.mapper.TeamMapper;
import com.example.app.mapper.UserMapper;
import com.example.app.model.User;

@Service
public class UserService {

	private static final int USER_MANAGEMENT_MIN_LEVEL = 8;
	private static final int MIN_PASSWORD_LENGTH = 8;
	private static final int MAX_PASSWORD_BYTES = 72;
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

	private final UserMapper userMapper;
	private final RoleMapper roleMapper;
	private final TeamMapper teamMapper;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public UserService(UserMapper userMapper, RoleMapper roleMapper, TeamMapper teamMapper) {
		this.userMapper = userMapper;
		this.roleMapper = roleMapper;
		this.teamMapper = teamMapper;
	}

	public int getUserLevel(User actor) {
		if (actor == null || actor.getRoleId() == null) {
			return 0;
		}
		return roleMapper.findRoleLevelById(actor.getRoleId()).orElse(0);
	}

	public boolean canManageUsers(User actor) {
		return getUserLevel(actor) >= USER_MANAGEMENT_MIN_LEVEL;
	}

	public List<User> findAllUsers(User actor) {
		if (!canManageUsers(actor)) {
			throw new SecurityException("ユーザー一覧を閲覧する権限がありません。");
		}
		return userMapper.findAll();
	}

	@Transactional
	public User registerUser(User actor, User newUser, String rawPassword) {
		if (!canManageUsers(actor)) {
			throw new SecurityException("ユーザーを追加登録する権限がありません。");
		}
		if (newUser == null) {
			throw new IllegalArgumentException("ユーザー情報が指定されていません。");
		}

		String employeeCode = newUser.getEmployeeCode() != null ? newUser.getEmployeeCode().trim() : "";
		String username = newUser.getUsername() != null ? newUser.getUsername().trim() : "";
		String email = newUser.getEmail() != null ? newUser.getEmail().trim() : "";

		if (employeeCode.isEmpty() || employeeCode.length() > 20) {
			throw new IllegalArgumentException("社員コードは1〜20文字で入力してください。");
		}
		if (username.isEmpty() || username.length() > 50) {
			throw new IllegalArgumentException("氏名は1〜50文字で入力してください。");
		}
		if (email.isEmpty() || email.length() > 100 || !EMAIL_PATTERN.matcher(email).matches()) {
			throw new IllegalArgumentException("有効なメールアドレスを100文字以内で入力してください。");
		}

		if (rawPassword == null || rawPassword.isBlank()) {
			throw new IllegalArgumentException("パスワードは必須です。");
		}
		if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
			throw new IllegalArgumentException("パスワードは" + MIN_PASSWORD_LENGTH + "文字以上で入力してください。");
		}
		if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
			throw new IllegalArgumentException("パスワードが長すぎます（72バイト以内にしてください）。");
		}
		if (newUser.getRoleId() == null) {
			throw new IllegalArgumentException("権限ロールを選択してください。");
		}

		int actorLevel = getUserLevel(actor);
		int targetRoleLevel = roleMapper.findRoleLevelById(newUser.getRoleId())
				.orElseThrow(() -> new IllegalArgumentException("指定されたロールが存在しません。"));

		if (targetRoleLevel > actorLevel) {
			throw new SecurityException("自身の権限レベルを超えるロールは付与できません。");
		}

		if (newUser.getTeamId() != null && teamMapper.findById(newUser.getTeamId()).isEmpty()) {
			throw new IllegalArgumentException("指定されたチームが存在しません。");
		}

		if (userMapper.findAnyByEmail(email).isPresent()) {
			throw new IllegalArgumentException("このメールアドレスはすでに登録されています。");
		}
		if (userMapper.findByEmployeeCode(employeeCode).isPresent()) {
			throw new IllegalArgumentException("この社員コードはすでに登録されています。");
		}

		newUser.setEmployeeCode(employeeCode);
		newUser.setUsername(username);
		newUser.setEmail(email);
		newUser.setPassword(passwordEncoder.encode(rawPassword));
		if (newUser.getIsActive() == null) {
			newUser.setIsActive(true);
		}

		userMapper.insert(newUser);
		newUser.setPassword(null);
		return newUser;
	}

	@Transactional
	public void deactivateUser(User actor, Long targetUserId) {
		updateUserActiveStatus(actor, targetUserId, false);
	}

	@Transactional
	public void activateUser(User actor, Long targetUserId) {
		updateUserActiveStatus(actor, targetUserId, true);
	}

	private void updateUserActiveStatus(User actor, Long targetUserId, boolean active) {
		if (!canManageUsers(actor)) {
			throw new SecurityException("ユーザーの状態を変更する権限がありません。");
		}
		if (!active && actor.getId() != null && actor.getId().equals(targetUserId)) {
			throw new IllegalStateException("自分自身のアカウントは無効化できません。");
		}

		User target = userMapper.findAnyById(targetUserId)
				.orElseThrow(() -> new IllegalArgumentException("対象のユーザーが見つかりません。"));
		int actorLevel = getUserLevel(actor);
		int targetLevel = getUserLevel(target);
		if (targetLevel > actorLevel) {
			throw new SecurityException("自身より高い権限レベルのユーザーは操作できません。");
		}

		int updated = userMapper.updateActive(targetUserId, active);
		if (updated == 0) {
			throw new IllegalArgumentException("対象のユーザーが見つかりません。");
		}
	}
}

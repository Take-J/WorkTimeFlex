package com.example.app.service;

import java.util.List;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.app.mapper.RoleMapper;
import com.example.app.mapper.UserMapper;
import com.example.app.model.User;

@Service
public class UserService {

	private static final int USER_MANAGEMENT_MIN_LEVEL = 8;

	private final UserMapper userMapper;
	private final RoleMapper roleMapper;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public UserService(UserMapper userMapper, RoleMapper roleMapper) {
		this.userMapper = userMapper;
		this.roleMapper = roleMapper;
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

		int actorLevel = getUserLevel(actor);
		int targetRoleLevel = roleMapper.findRoleLevelById(newUser.getRoleId())
				.orElseThrow(() -> new IllegalArgumentException("指定されたロールが存在しません。"));

		if (targetRoleLevel > actorLevel) {
			throw new SecurityException("自身の権限レベルを超えるロールは付与できません。");
		}

		if (rawPassword == null || rawPassword.isBlank()) {
			throw new IllegalArgumentException("パスワードは必須です。");
		}

		if (userMapper.findAnyByEmail(newUser.getEmail()).isPresent()) {
			throw new IllegalArgumentException("このメールアドレスはすでに登録されています。");
		}

		if (userMapper.findByEmployeeCode(newUser.getEmployeeCode()).isPresent()) {
			throw new IllegalArgumentException("この社員コードはすでに登録されています。");
		}

		newUser.setPassword(passwordEncoder.encode(rawPassword));
		if (newUser.getIsActive() == null) {
			newUser.setIsActive(true);
		}

		userMapper.insert(newUser);
		return newUser;
	}

	@Transactional
	public void deactivateUser(User actor, Long targetUserId) {
		if (!canManageUsers(actor)) {
			throw new SecurityException("ユーザーを無効化する権限がありません。");
		}
		if (actor.getId() != null && actor.getId().equals(targetUserId)) {
			throw new IllegalStateException("自分自身のアカウントは無効化できません。");
		}

		int updated = userMapper.updateActive(targetUserId, false);
		if (updated == 0) {
			throw new IllegalArgumentException("対象のユーザーが見つかりません。");
		}
	}
}
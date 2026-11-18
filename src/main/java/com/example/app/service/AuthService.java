package com.example.app.service;

import java.util.Optional;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; // ←これ
import org.springframework.stereotype.Service;

import com.example.app.mapper.UserMapper;
import com.example.app.model.User;

@Service
public class AuthService {

	private final UserMapper userMapper;

	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	AuthService(UserMapper userMapper) {
		this.userMapper = userMapper;
	}

	/**
	 * ログイン認証処理
	 * @return 認証成功したUserオブジェクト、失敗時はOptional.empty()
	 */
	public Optional<User> authenticate(String email, String rawPassword) {
		Optional<User> userOpt = userMapper.findByEmail(email);
		if (userOpt.isPresent()) {
			User user = userOpt.get();
			// パスワードの照合
			if (passwordEncoder.matches(rawPassword, user.getPassword())) {
				return Optional.of(user);
			}
		}
		return Optional.empty();
	}
}
package com.example.app.service;

import java.util.Optional;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.app.mapper.UserMapper;
import com.example.app.model.User;

@Service
public class AuthService {

	private final UserMapper userMapper;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public AuthService(UserMapper userMapper) {
		this.userMapper = userMapper;
	}

	/**
	 * ログイン認証処理（認証成功時はパスワードハッシュを消去したUserを返す）
	 * @return 認証成功したUserオブジェクト、失敗時はOptional.empty()
	 */
	public Optional<User> authenticate(String email, String rawPassword) {
		if (email == null || email.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
			return Optional.empty();
		}
		Optional<User> userOpt = userMapper.findByEmail(email.trim());
		if (userOpt.isPresent()) {
			User user = userOpt.get();
			if (passwordEncoder.matches(rawPassword, user.getPassword())) {
				user.setPassword(null);
				return Optional.of(user);
			}
		}
		return Optional.empty();
	}
}

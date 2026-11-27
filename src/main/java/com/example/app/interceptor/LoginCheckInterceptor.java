package com.example.app.interceptor;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.example.app.config.CsrfTokenUtil;
import com.example.app.mapper.UserMapper;
import com.example.app.model.User;

@Component
public class LoginCheckInterceptor implements HandlerInterceptor {

	private final UserMapper userMapper;

	public LoginCheckInterceptor(UserMapper userMapper) {
		this.userMapper = userMapper;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
		HttpSession session = request.getSession(false);
		Object attr = (session != null) ? session.getAttribute("loginUser") : null;
		if (!(attr instanceof User sessionUser) || sessionUser.getId() == null) {
			rejectUnauthorized(request, response);
			return false;
		}

		// DB上の最新状態（有効フラグ・権限ロール等）を再検証して反映
		Optional<User> freshUserOpt = userMapper.findActiveById(sessionUser.getId());
		if (freshUserOpt.isEmpty() || !Boolean.TRUE.equals(freshUserOpt.get().getIsActive())) {
			session.invalidate();
			rejectUnauthorized(request, response);
			return false;
		}

		User freshUser = freshUserOpt.get();
		freshUser.setPassword(null);
		session.setAttribute("loginUser", freshUser);
		CsrfTokenUtil.getOrCreateToken(session);
		return true;
	}

	private void rejectUnauthorized(HttpServletRequest request, HttpServletResponse response) throws Exception {
		if (request.getRequestURI().startsWith("/api/")) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "セッションが切れています。再度ログインしてください。");
		} else {
			response.sendRedirect("/login");
		}
	}
}

package com.example.app.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LoginCheckInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
		HttpSession session = request.getSession(false);
		if (session == null || session.getAttribute("loginUser") == null) {
			if (request.getRequestURI().startsWith("/api/")) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "セッションが切れています。再度ログインしてください。");
			} else {
				response.sendRedirect("/login");
			}
			return false;
		}
		return true;
	}
}

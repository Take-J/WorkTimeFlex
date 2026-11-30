package com.example.app.interceptor;

import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.example.app.config.CsrfTokenUtil;

@Component
public class CsrfInterceptor implements HandlerInterceptor {

	private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws Exception {
		if (SAFE_METHODS.contains(request.getMethod())) {
			return true;
		}

		HttpSession session = request.getSession(false);
		String submittedToken = request.getHeader(CsrfTokenUtil.HEADER_NAME);
		if (submittedToken == null || submittedToken.isBlank()) {
			submittedToken = request.getParameter(CsrfTokenUtil.PARAM_NAME);
		}

		if (!CsrfTokenUtil.isValid(session, submittedToken)) {
			if (request.getRequestURI().startsWith("/api/")) {
				response.sendError(HttpServletResponse.SC_FORBIDDEN, "不正なリクエストです（CSRFトークン検証失敗）。");
			} else if ("/login".equals(request.getRequestURI())) {
				response.sendRedirect("/login?error=session");
			} else {
				response.sendError(HttpServletResponse.SC_FORBIDDEN, "不正なリクエストです。ページを再読み込みしてください。");
			}
			return false;
		}

		return true;
	}
}

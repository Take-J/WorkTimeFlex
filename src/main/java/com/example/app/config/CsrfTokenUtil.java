package com.example.app.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import jakarta.servlet.http.HttpSession;

public final class CsrfTokenUtil {

	public static final String SESSION_ATTR = "CSRF_TOKEN";
	public static final String PARAM_NAME = "_csrf";
	public static final String HEADER_NAME = "X-CSRF-TOKEN";

	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private CsrfTokenUtil() {
	}

	public static String getOrCreateToken(HttpSession session) {
		Object existing = session.getAttribute(SESSION_ATTR);
		if (existing instanceof String token && !token.isBlank()) {
			return token;
		}
		return rotateToken(session);
	}

	public static String rotateToken(HttpSession session) {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		session.setAttribute(SESSION_ATTR, token);
		return token;
	}

	public static boolean isValid(HttpSession session, String submittedToken) {
		if (session == null || submittedToken == null || submittedToken.isBlank()) {
			return false;
		}
		Object expectedObj = session.getAttribute(SESSION_ATTR);
		if (!(expectedObj instanceof String expected) || expected.isBlank()) {
			return false;
		}
		return MessageDigest.isEqual(
				expected.getBytes(StandardCharsets.UTF_8),
				submittedToken.getBytes(StandardCharsets.UTF_8));
	}
}

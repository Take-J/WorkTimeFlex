package com.example.app.interceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import com.example.app.config.CsrfTokenUtil;
import com.example.app.mapper.UserMapper;
import com.example.app.model.User;

@ExtendWith(MockitoExtension.class)
class SecurityInterceptorTest {

	@Mock
	private UserMapper userMapper;

	private LoginCheckInterceptor loginCheckInterceptor;
	private CsrfInterceptor csrfInterceptor;

	@BeforeEach
	void setUp() {
		loginCheckInterceptor = new LoginCheckInterceptor(userMapper);
		csrfInterceptor = new CsrfInterceptor();
	}

	@Test
	void loginCheck_rejectsDeactivatedUserAndRefreshesActiveUser() throws Exception {
		User sessionUser = new User();
		sessionUser.setId(4L);
		sessionUser.setRoleId(1L);

		MockHttpSession session = new MockHttpSession();
		session.setAttribute("loginUser", sessionUser);

		MockHttpServletRequest apiReq = new MockHttpServletRequest("GET", "/api/attendance/status");
		apiReq.setSession(session);
		MockHttpServletResponse apiRes = new MockHttpServletResponse();

		when(userMapper.findActiveById(4L)).thenReturn(Optional.empty());
		assertFalse(loginCheckInterceptor.preHandle(apiReq, apiRes, new Object()));
		assertEquals(401, apiRes.getStatus());

		User activeFresh = new User();
		activeFresh.setId(5L);
		activeFresh.setRoleId(3L);
		activeFresh.setIsActive(true);

		MockHttpSession validSession = new MockHttpSession();
		User oldUser = new User();
		oldUser.setId(5L);
		oldUser.setRoleId(1L);
		validSession.setAttribute("loginUser", oldUser);

		MockHttpServletRequest pageReq = new MockHttpServletRequest("GET", "/dashboard");
		pageReq.setSession(validSession);
		MockHttpServletResponse pageRes = new MockHttpServletResponse();

		when(userMapper.findActiveById(5L)).thenReturn(Optional.of(activeFresh));
		assertTrue(loginCheckInterceptor.preHandle(pageReq, pageRes, new Object()));
		User refreshed = (User) validSession.getAttribute("loginUser");
		assertEquals(3L, refreshed.getRoleId());
		assertNull(refreshed.getPassword());
	}

	@Test
	void csrfInterceptor_validatesTokenOnPostRequests() throws Exception {
		MockHttpSession session = new MockHttpSession();
		String token = CsrfTokenUtil.getOrCreateToken(session);

		MockHttpServletRequest badPost = new MockHttpServletRequest("POST", "/users/register");
		badPost.setSession(session);
		MockHttpServletResponse badRes = new MockHttpServletResponse();
		assertFalse(csrfInterceptor.preHandle(badPost, badRes, new Object()));
		assertEquals(403, badRes.getStatus());

		MockHttpServletRequest goodFormPost = new MockHttpServletRequest("POST", "/users/register");
		goodFormPost.setSession(session);
		goodFormPost.setParameter(CsrfTokenUtil.PARAM_NAME, token);
		MockHttpServletResponse goodFormRes = new MockHttpServletResponse();
		assertTrue(csrfInterceptor.preHandle(goodFormPost, goodFormRes, new Object()));

		MockHttpServletRequest goodHeaderPost = new MockHttpServletRequest("POST", "/api/attendance/clock-in");
		goodHeaderPost.setSession(session);
		goodHeaderPost.addHeader(CsrfTokenUtil.HEADER_NAME, token);
		MockHttpServletResponse goodHeaderRes = new MockHttpServletResponse();
		assertTrue(csrfInterceptor.preHandle(goodHeaderPost, goodHeaderRes, new Object()));
	}
}

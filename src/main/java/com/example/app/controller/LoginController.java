package com.example.app.controller;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.app.config.CsrfTokenUtil;
import com.example.app.model.User;
import com.example.app.service.AuthService;

@Controller
public class LoginController {

	private final AuthService authService;

	public LoginController(AuthService authService) {
		this.authService = authService;
	}

	@GetMapping("/")
	public String rootRedirect(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null && session.getAttribute("loginUser") != null) {
			return "redirect:/dashboard";
		}
		return "redirect:/login";
	}

	@GetMapping("/login")
	public String loginPage(HttpServletRequest request, Model model) {
		HttpSession session = request.getSession(true);
		String token = CsrfTokenUtil.getOrCreateToken(session);
		model.addAttribute("csrfToken", token);
		return "login";
	}

	@PostMapping("/login")
	public String login(
			@RequestParam("email") String email,
			@RequestParam("password") String password,
			HttpServletRequest request,
			Model model) {

		Optional<User> userOpt = authService.authenticate(email, password);
		if (userOpt.isPresent()) {
			// セッション固定攻撃対策としてセッションIDを再発行し、CSRFトークンをローテーション
			HttpSession session = request.getSession(true);
			request.changeSessionId();
			session.setAttribute("loginUser", userOpt.get());
			CsrfTokenUtil.rotateToken(session);
			return "redirect:/dashboard";
		} else {
			model.addAttribute("error", "メールアドレスまたはパスワードが間違っています。");
			return "login";
		}
	}

	@GetMapping("/logout")
	public String logout(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return "redirect:/login?logout";
	}
}

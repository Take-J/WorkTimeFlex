package com.example.app.controller;

import java.util.Optional;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.app.model.User;
import com.example.app.service.AuthService;

@Controller
public class LoginController {

	@Autowired
	private AuthService authService;

	@GetMapping("/")
	public String rootRedirect(HttpSession session) {
		if (session.getAttribute("loginUser") != null) {
			return "redirect:/dashboard";
		}
		return "redirect:/login";
	}

	@GetMapping("/login")
	public String loginPage() {
		return "login";
	}

	@PostMapping("/login")
	public String login(
			@RequestParam("email") String email,
			@RequestParam("password") String password,
			HttpSession session,
			Model model) {

		Optional<User> userOpt = authService.authenticate(email, password);
		if (userOpt.isPresent()) {
			// セッションにログインユーザー情報を保存
			session.setAttribute("loginUser", userOpt.get());
			return "redirect:/dashboard";
		} else {
			model.addAttribute("error", "メールアドレスまたはパスワードが間違っています。");
			return "login";
		}
	}

	@GetMapping("/logout")
	public String logout(HttpSession session) {
		session.invalidate(); // セッション破棄
		return "redirect:/login?logout";
	}
}
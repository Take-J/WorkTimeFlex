package com.example.app.controller;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.app.model.User;
import com.example.app.service.UserService;

@Controller
public class ViewController {

	private final UserService userService;

	public ViewController(UserService userService) {
		this.userService = userService;
	}

	// SC-02: ダッシュボード（メイン）
	@GetMapping("/dashboard")
	public String dashboardPage(HttpSession session, Model model) {
		Object obj = session.getAttribute("loginUser");
		User loginUser = (obj instanceof User user) ? user : null;

		if (loginUser == null) {
			return "redirect:/login";
		}

		boolean canManageUsers = loginUser != null && userService.canManageUsers(loginUser);
		model.addAttribute("loginUser", loginUser);
		model.addAttribute("canManageUsers", canManageUsers);

		return "dashboard"; // dashboard.html を返す
	}
}
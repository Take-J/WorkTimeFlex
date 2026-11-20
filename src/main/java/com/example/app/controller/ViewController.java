package com.example.app.controller;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.example.app.model.User;
import com.example.app.service.AttendanceService;
import com.example.app.service.UserService;

@Controller
public class ViewController {

	private final UserService userService;
	private final AttendanceService attendanceService;

	public ViewController(UserService userService, AttendanceService attendanceService) {
		this.userService = userService;
		this.attendanceService = attendanceService;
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
		int roleLevel = attendanceService.getRoleLevel(loginUser);
		boolean canManageAttendance = roleLevel >= 5
				|| attendanceService.canViewAllAttendances(roleLevel)
				|| attendanceService.canEditAttendance(roleLevel);

		model.addAttribute("loginUser", loginUser);
		model.addAttribute("canManageUsers", canManageUsers);
		model.addAttribute("roleLevel", roleLevel);
		model.addAttribute("canManageAttendance", canManageAttendance);

		return "dashboard"; // dashboard.html を返す
	}
}
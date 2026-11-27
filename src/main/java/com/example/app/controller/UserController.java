package com.example.app.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.app.mapper.RoleMapper;
import com.example.app.mapper.TeamMapper;
import com.example.app.model.Role;
import com.example.app.model.Team;
import com.example.app.model.User;
import com.example.app.service.UserService;

@Controller
@RequestMapping("/users")
public class UserController {

	private final UserService userService;
	private final RoleMapper roleMapper;
	private final TeamMapper teamMapper;

	public UserController(UserService userService, RoleMapper roleMapper, TeamMapper teamMapper) {
		this.userService = userService;
		this.roleMapper = roleMapper;
		this.teamMapper = teamMapper;
	}

	private User getLoginUser(HttpSession session) {
		Object obj = session.getAttribute("loginUser");
		if (obj instanceof User user) {
			return user;
		}
		return null;
	}

	@GetMapping
	public String showUsers(HttpSession session, Model model, RedirectAttributes redirectAttributes) {
		User loginUser = getLoginUser(session);
		if (loginUser == null) {
			return "redirect:/login";
		}

		if (!userService.canManageUsers(loginUser)) {
			redirectAttributes.addFlashAttribute("errorMessage", "ユーザー管理画面にアクセスする権限がありません。");
			return "redirect:/dashboard";
		}

		int actorLevel = userService.getUserLevel(loginUser);
		List<User> users = userService.findAllUsers(loginUser);
		List<Role> allRoles = roleMapper.findAllOrderByLevelDesc();
		List<Role> assignableRoles = allRoles.stream()
				.filter(r -> r.getRoleLevel() != null && r.getRoleLevel() <= actorLevel)
				.toList();
		List<Team> teams = teamMapper.findAll();

		Map<Long, String> roleNameMap = allRoles.stream()
				.collect(Collectors.toMap(
						Role::getId,
						r -> r.getRoleName() + " (Lv." + r.getRoleLevel() + ")",
						(a, b) -> a));
		Map<Long, String> teamNameMap = teams.stream()
				.collect(Collectors.toMap(Team::getId, Team::getTeamName, (a, b) -> a));

		model.addAttribute("loginUser", loginUser);
		model.addAttribute("actorLevel", actorLevel);
		model.addAttribute("users", users);
		model.addAttribute("roles", assignableRoles);
		model.addAttribute("teams", teams);
		model.addAttribute("roleNameMap", roleNameMap);
		model.addAttribute("teamNameMap", teamNameMap);
		if (!model.containsAttribute("newUser")) {
			User formUser = new User();
			formUser.setIsActive(true);
			model.addAttribute("newUser", formUser);
		}
		return "users";
	}

	@PostMapping("/register")
	public String registerUser(
			@ModelAttribute("newUser") User newUser,
			@RequestParam("rawPassword") String rawPassword,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = getLoginUser(session);
		if (loginUser == null) {
			return "redirect:/login";
		}

		try {
			userService.registerUser(loginUser, newUser, rawPassword);
			redirectAttributes.addFlashAttribute("successMessage", "ユーザーを追加登録しました。");
		} catch (SecurityException | IllegalArgumentException e) {
			redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
		}
		return "redirect:/users";
	}

	@PostMapping("/{id}/deactivate")
	public String deactivateUser(
			@PathVariable("id") Long targetUserId,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = getLoginUser(session);
		if (loginUser == null) {
			return "redirect:/login";
		}

		try {
			userService.deactivateUser(loginUser, targetUserId);
			redirectAttributes.addFlashAttribute("successMessage", "ユーザーを無効化しました。");
		} catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
			redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
		}
		return "redirect:/users";
	}

	@PostMapping("/{id}/activate")
	public String activateUser(
			@PathVariable("id") Long targetUserId,
			HttpSession session,
			RedirectAttributes redirectAttributes) {

		User loginUser = getLoginUser(session);
		if (loginUser == null) {
			return "redirect:/login";
		}

		try {
			userService.activateUser(loginUser, targetUserId);
			redirectAttributes.addFlashAttribute("successMessage", "ユーザーを有効化しました。");
		} catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
			redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
		}
		return "redirect:/users";
	}
}

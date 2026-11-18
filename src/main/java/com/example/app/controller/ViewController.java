package com.example.app.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewController {

	// SC-02: ダッシュボード（メイン）
	@GetMapping("/dashboard")
	public String dashboardPage() {
		return "dashboard"; // dashboard.html を返す
	}

	// SC-03: 勤怠履歴・月次集計画面
	@GetMapping("/history")
	public String historyPage() {
		return "history"; // history.html を返す
	}
}
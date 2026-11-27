package com.example.app.config;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(Exception.class)
	public Object handleException(HttpServletRequest request, Exception ex) {
		log.error("Unhandled exception on {}", request.getRequestURI(), ex);

		if (request.getRequestURI().startsWith("/api/")) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("サーバー内部エラーが発生しました。");
		}

		ModelAndView mav = new ModelAndView("error");
		mav.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
		mav.addObject("statusCode", HttpStatus.INTERNAL_SERVER_ERROR.value());
		mav.addObject("errorMessage", "処理中にエラーが発生しました。時間をおいて再度お試しください。");
		return mav;
	}
}

package com.example.app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.example.app.interceptor.CsrfInterceptor;
import com.example.app.interceptor.LoginCheckInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final LoginCheckInterceptor loginCheckInterceptor;
	private final CsrfInterceptor csrfInterceptor;

	public WebConfig(LoginCheckInterceptor loginCheckInterceptor, CsrfInterceptor csrfInterceptor) {
		this.loginCheckInterceptor = loginCheckInterceptor;
		this.csrfInterceptor = csrfInterceptor;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(loginCheckInterceptor)
				.addPathPatterns("/**")
				.excludePathPatterns("/", "/login", "/logout", "/css/**", "/js/**", "/error")
				.order(1);

		registry.addInterceptor(csrfInterceptor)
				.addPathPatterns("/**")
				.excludePathPatterns("/css/**", "/js/**", "/error")
				.order(2);
	}
}

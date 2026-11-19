package com.example.app;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.app.mapper") // ←この1行を追加！
public class WorkTimeFlexApplication {

	public static void main(String[] args) {
		SpringApplication.run(WorkTimeFlexApplication.class, args);
	}

}

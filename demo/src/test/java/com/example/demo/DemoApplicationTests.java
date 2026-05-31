package com.example.demo;

import com.example.demo.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DemoApplicationTests {

	@Autowired
	private BookRepository bookRepository;

	@Test
	void contextLoads() {
		System.out.println("--- PRINTING BOOK IMAGE URLS ---");
		bookRepository.findAll().forEach(b -> {
			System.out.println("BOOK ID: " + b.getId() + ", NAME: " + b.getName() + ", IMAGE_URL: " + b.getImageUrl());
		});
		System.out.println("--- END PRINTING ---");
	}

}


package com.workspace;

import com.workspace.service.TypeEquipementService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;


@SpringBootApplication
public class WorkspaceApplication {

	public static void main(String[] args) {
		SpringApplication.run(WorkspaceApplication.class, args);
	}

	@Bean
	ApplicationRunner initialiserTypesEquipement(TypeEquipementService service) {
		return args -> service.initialiserCategories();
	}

}

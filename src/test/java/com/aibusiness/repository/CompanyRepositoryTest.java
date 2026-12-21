package com.aibusiness.repository;
import com.aibusiness.entity.Company;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.autoconfigure.jdbc
        .AutoConfigureTestDatabase;

import org.springframework.boot.test.autoconfigure.orm.jpa
        .DataJpaTest;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class CompanyRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndRetrieveCompany() {

        Company company =
                new Company("RenoFlow Test Company");

        Company savedCompany =
                companyRepository.saveAndFlush(company);

        assertNotNull(savedCompany.getId());

        entityManager.clear();

        Company retrievedCompany =
                companyRepository
                        .findById(savedCompany.getId())
                        .orElseThrow();

        assertEquals(
                "RenoFlow Test Company",
                retrievedCompany.getName()
        );

        assertNotNull(retrievedCompany.getCreatedAt());

        System.out.println(
                "\n===== COMPANY DATABASE TEST ====="
        );

        System.out.println(
                "ID: " + retrievedCompany.getId()
        );

        System.out.println(
                "Name: " + retrievedCompany.getName()
        );

        System.out.println(
                "Created at: "
                        + retrievedCompany.getCreatedAt()
        );

        System.out.println("Result: SUCCESS");

        System.out.println(
                "=================================\n"
        );
    }
}
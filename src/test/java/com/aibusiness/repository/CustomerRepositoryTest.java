package com.aibusiness.repository;

import com.aibusiness.entity.Company;
import com.aibusiness.entity.Customer;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class CustomerRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveCustomerWithCompany() {

        Company company = companyRepository.saveAndFlush(
                new Company("Warsaw Renovations")
        );

        Customer customer = new Customer(
                company,
                "Sarah",
                "sarah@example.com",
                null
        );

        Customer savedCustomer =
                customerRepository.saveAndFlush(customer);

        assertNotNull(savedCustomer.getId());

        entityManager.clear();

        Customer retrievedCustomer =
                customerRepository.findById(
                        savedCustomer.getId()
                ).orElseThrow();

        assertEquals(
                "Sarah",
                retrievedCustomer.getName()
        );

        assertEquals(
                "sarah@example.com",
                retrievedCustomer.getEmail()
        );

        assertEquals(
                company.getId(),
                retrievedCustomer.getCompany().getId()
        );

        assertEquals(
                "Warsaw Renovations",
                retrievedCustomer.getCompany().getName()
        );

        assertNotNull(retrievedCustomer.getCreatedAt());
        assertNotNull(retrievedCustomer.getUpdatedAt());

        System.out.println(
                "\n===== CUSTOMER DATABASE TEST ====="
        );

        System.out.println(
                "Customer ID: " + retrievedCustomer.getId()
        );

        System.out.println(
                "Customer: " + retrievedCustomer.getName()
        );

        System.out.println(
                "Company: "
                        + retrievedCustomer.getCompany().getName()
        );

        System.out.println("Relationship: SUCCESS");
        System.out.println("=================================\n");
    }

    @Test
    void shouldRejectCustomerWithoutContactDetails() {

        Company company =
                new Company("Test Company");

        assertThrows(
                IllegalArgumentException.class,
                () -> new Customer(
                        company,
                        "Ahmed",
                        null,
                        null
                )
        );
    }

    @Test
    void shouldOnlyReturnCustomersForRequestedCompany() {

        Company companyA = companyRepository.saveAndFlush(
                new Company("Company A")
        );

        Company companyB = companyRepository.saveAndFlush(
                new Company("Company B")
        );

        Customer sarah = customerRepository.saveAndFlush(
                new Customer(
                        companyA,
                        "Sarah",
                        "sarah@example.com",
                        null
                )
        );

        Customer ahmed = customerRepository.saveAndFlush(
                new Customer(
                        companyB,
                        "Ahmed",
                        "ahmed@example.com",
                        null
                )
        );

        entityManager.clear();

        assertEquals(
                1L,
                customerRepository.countByCompany_Id(
                        companyA.getId()
                )
        );

        assertEquals(
                1L,
                customerRepository.countByCompany_Id(
                        companyB.getId()
                )
        );

        assertTrue(
                customerRepository.findByIdAndCompany_Id(
                        sarah.getId(),
                        companyA.getId()
                ).isPresent()
        );

        assertTrue(
                customerRepository.findByIdAndCompany_Id(
                        ahmed.getId(),
                        companyA.getId()
                ).isEmpty()
        );

        assertTrue(
                customerRepository.findByIdAndCompany_Id(
                        sarah.getId(),
                        companyB.getId()
                ).isEmpty()
        );

        System.out.println(
                "\nCompany-specific queries: SUCCESS\n"
        );
    }
}
package com.aibusiness.service;

import com.aibusiness.dto.DashboardStats;

import com.aibusiness.entity.Company;
import com.aibusiness.entity.Customer;
import com.aibusiness.entity.Project;
import com.aibusiness.entity.ProjectStatus;

import com.aibusiness.repository.CompanyRepository;
import com.aibusiness.repository.CustomerRepository;
import com.aibusiness.repository.ProjectRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(DashboardService.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class DashboardServiceTest {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private Company company;

    @BeforeEach
    void setUp() {

        company = companyRepository.saveAndFlush(
                new Company("RenoFlow Test Company")
        );
    }

    private Customer createCustomer(
            Company owner,
            String name,
            String email
    ) {

        return customerRepository.saveAndFlush(
                new Customer(
                        owner,
                        name,
                        email,
                        null
                )
        );
    }

    private Project createProject(
            Customer customer,
            String projectType,
            ProjectStatus status
    ) {

        Project project = new Project(
                customer,
                projectType,
                "$15,000",
                "Warsaw",
                "March",
                null
        );

        project.setStatus(status);

        return projectRepository.saveAndFlush(project);
    }

    @Test
    void shouldReturnZeroForEmptyCompany() {

        DashboardStats stats =
                dashboardService.getStatistics(
                        company.getId()
                );

        assertEquals(0L, stats.totalCustomers());
        assertEquals(0L, stats.totalProjects());
        assertEquals(0L, stats.newProjects());
        assertEquals(0L, stats.contactedProjects());
        assertEquals(0L, stats.qualifiedProjects());
        assertEquals(0L, stats.quotedProjects());
        assertEquals(0L, stats.acceptedProjects());
        assertEquals(0L, stats.inProgressProjects());
        assertEquals(0L, stats.completedProjects());
        assertEquals(0L, stats.cancelledProjects());

        System.out.println(
                "\nEmpty dashboard statistics: SUCCESS"
        );
    }

    @Test
    void shouldCalculateDashboardStatistics() {

        Customer sarah = createCustomer(
                company,
                "Sarah",
                "sarah@example.com"
        );

        Customer michael = createCustomer(
                company,
                "Michael",
                "michael@example.com"
        );

        Customer daniel = createCustomer(
                company,
                "Daniel",
                "daniel@example.com"
        );

        createProject(
                sarah,
                "Kitchen renovation",
                ProjectStatus.NEW
        );

        createProject(
                sarah,
                "Bathroom renovation",
                ProjectStatus.COMPLETED
        );

        createProject(
                michael,
                "Living room renovation",
                ProjectStatus.NEW
        );

        createProject(
                daniel,
                "Bedroom renovation",
                ProjectStatus.IN_PROGRESS
        );

        createProject(
                daniel,
                "Garden renovation",
                ProjectStatus.QUOTED
        );

        entityManager.clear();

        DashboardStats stats =
                dashboardService.getStatistics(
                        company.getId()
                );

        assertEquals(3L, stats.totalCustomers());
        assertEquals(5L, stats.totalProjects());
        assertEquals(2L, stats.newProjects());
        assertEquals(1L, stats.completedProjects());
        assertEquals(1L, stats.inProgressProjects());
        assertEquals(1L, stats.quotedProjects());

        assertEquals(0L, stats.cancelledProjects());
        assertEquals(0L, stats.acceptedProjects());
        assertEquals(0L, stats.contactedProjects());
        assertEquals(0L, stats.qualifiedProjects());

        System.out.println(
                "\n===== RENOFLOW DASHBOARD TEST ====="
        );

        System.out.println(
                "Total customers: " + stats.totalCustomers()
        );

        System.out.println(
                "Total projects: " + stats.totalProjects()
        );

        System.out.println(
                "New projects: " + stats.newProjects()
        );

        System.out.println(
                "Quoted projects: " + stats.quotedProjects()
        );

        System.out.println(
                "In progress: " + stats.inProgressProjects()
        );

        System.out.println(
                "Completed: " + stats.completedProjects()
        );

        System.out.println("Result: SUCCESS");

        System.out.println(
                "===================================\n"
        );
    }

    @Test
    void shouldUpdateStatisticsAfterStatusChange() {

        Customer customer = createCustomer(
                company,
                "Sarah",
                "sarah@example.com"
        );

        Project project = createProject(
                customer,
                "Kitchen renovation",
                ProjectStatus.NEW
        );

        DashboardStats before =
                dashboardService.getStatistics(
                        company.getId()
                );

        assertEquals(1L, before.newProjects());
        assertEquals(0L, before.contactedProjects());

        project.setStatus(ProjectStatus.CONTACTED);

        projectRepository.saveAndFlush(project);

        entityManager.clear();

        DashboardStats after =
                dashboardService.getStatistics(
                        company.getId()
                );

        assertEquals(0L, after.newProjects());
        assertEquals(1L, after.contactedProjects());

        assertEquals(1L, after.totalProjects());
        assertEquals(1L, after.totalCustomers());

        System.out.println(
                "\nDashboard status update: SUCCESS"
        );
    }

    @Test
    void shouldKeepCompanyStatisticsSeparate() {

        Company secondCompany =
                companyRepository.saveAndFlush(
                        new Company("Premium Renovations")
                );

        Customer sarah = createCustomer(
                company,
                "Sarah",
                "sarah@example.com"
        );

        Customer alex = createCustomer(
                secondCompany,
                "Alex",
                "alex@example.com"
        );

        createProject(
                sarah,
                "Kitchen renovation",
                ProjectStatus.NEW
        );

        createProject(
                alex,
                "Bathroom renovation",
                ProjectStatus.COMPLETED
        );

        createProject(
                alex,
                "Bedroom renovation",
                ProjectStatus.IN_PROGRESS
        );

        entityManager.clear();

        DashboardStats firstStats =
                dashboardService.getStatistics(
                        company.getId()
                );

        DashboardStats secondStats =
                dashboardService.getStatistics(
                        secondCompany.getId()
                );

        assertEquals(1L, firstStats.totalCustomers());
        assertEquals(1L, firstStats.totalProjects());
        assertEquals(1L, firstStats.newProjects());
        assertEquals(0L, firstStats.completedProjects());
        assertEquals(0L, firstStats.inProgressProjects());

        assertEquals(1L, secondStats.totalCustomers());
        assertEquals(2L, secondStats.totalProjects());
        assertEquals(0L, secondStats.newProjects());
        assertEquals(1L, secondStats.completedProjects());
        assertEquals(1L, secondStats.inProgressProjects());

        System.out.println(
                "\nCompany-specific statistics: SUCCESS"
        );
    }
}
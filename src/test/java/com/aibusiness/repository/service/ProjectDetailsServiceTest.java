package com.aibusiness.service;

import com.aibusiness.dto.ProjectDetails;

import com.aibusiness.entity.Company;
import com.aibusiness.entity.Customer;
import com.aibusiness.entity.Project;
import com.aibusiness.entity.ProjectStatus;
import com.aibusiness.entity.RenovationTask;
import com.aibusiness.entity.TaskStatus;

import com.aibusiness.repository.CompanyRepository;
import com.aibusiness.repository.CustomerRepository;
import com.aibusiness.repository.ProjectRepository;
import com.aibusiness.repository.RenovationTaskRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(ProjectDetailsService.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ProjectDetailsServiceTest {

    @Autowired
    private ProjectDetailsService projectDetailsService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private RenovationTaskRepository taskRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private Company company;
    private Customer customer;
    private Project project;

    @BeforeEach
    void setUp() {

        company = companyRepository.saveAndFlush(
                new Company("RenoFlow Test Company")
        );

        customer = customerRepository.saveAndFlush(
                new Customer(
                        company,
                        "Michael",
                        "michael@example.com",
                        "123456789"
                )
        );

        project = projectRepository.saveAndFlush(
                new Project(
                        customer,
                        "Living room renovation",
                        "$20,000",
                        "Warsaw",
                        "May",
                        "Wooden flooring"
                )
        );
    }

    private void createTask(
            String description,
            int position
    ) {

        taskRepository.saveAndFlush(
                new RenovationTask(
                        project,
                        description,
                        position
                )
        );
    }

    @Test
    void shouldRetrieveCompleteProjectDetails() {

        createTask("Repaint the walls", 1);

        createTask("Replace the lighting", 2);

        createTask("Install wooden flooring", 3);

        entityManager.clear();

        ProjectDetails details =
                projectDetailsService.getProjectDetails(
                        company.getId(),
                        project.getId()
                ).orElseThrow();

        assertEquals(
                project.getId(),
                details.projectId()
        );

        assertEquals(
                customer.getId(),
                details.customerId()
        );

        assertEquals("Michael", details.customerName());

        assertEquals(
                "michael@example.com",
                details.email()
        );

        assertEquals("123456789", details.phone());

        assertEquals(
                "Living room renovation",
                details.projectType()
        );

        assertEquals("$20,000", details.budget());

        assertEquals("Warsaw", details.location());

        assertEquals("May", details.timeline());

        assertEquals(
                "Wooden flooring",
                details.materials()
        );

        assertEquals(
                ProjectStatus.NEW,
                details.status()
        );

        assertNotNull(details.createdAt());

        assertNotNull(details.updatedAt());

        assertEquals(3, details.tasks().size());

        System.out.println(
                "\n===== PROJECT DETAILS TEST ====="
        );

        System.out.println(
                "Customer: " + details.customerName()
        );

        System.out.println(
                "Project: " + details.projectType()
        );

        System.out.println(
                "Budget: " + details.budget()
        );

        System.out.println(
                "Location: " + details.location()
        );

        System.out.println(
                "Timeline: " + details.timeline()
        );

        System.out.println(
                "Materials: " + details.materials()
        );

        System.out.println(
                "Status: " + details.status()
        );

        System.out.println("\nRenovation tasks:");

        details.tasks().forEach(task ->

                System.out.println(
                        task.position()
                                + ". "
                                + task.description()
                )
        );

        System.out.println("\nResult: SUCCESS");

        System.out.println(
                "================================\n"
        );
    }

    @Test
    void shouldReturnTasksInCorrectOrder() {

        createTask("Install wooden flooring", 3);

        createTask("Repaint the walls", 1);

        createTask("Replace the lighting", 2);

        entityManager.clear();

        ProjectDetails details =
                projectDetailsService.getProjectDetails(
                        company.getId(),
                        project.getId()
                ).orElseThrow();

        assertEquals(3, details.tasks().size());

        assertEquals(
                "Repaint the walls",
                details.tasks().get(0).description()
        );

        assertEquals(
                "Replace the lighting",
                details.tasks().get(1).description()
        );

        assertEquals(
                "Install wooden flooring",
                details.tasks().get(2).description()
        );

        assertEquals(
                TaskStatus.REQUESTED,
                details.tasks().get(0).status()
        );

        System.out.println(
                "Project task ordering: SUCCESS"
        );
    }

    @Test
    void shouldReturnEmptyForUnknownProject() {

        Optional<ProjectDetails> result =
                projectDetailsService.getProjectDetails(
                        company.getId(),
                        UUID.randomUUID()
                );

        assertTrue(result.isEmpty());

        System.out.println(
                "Unknown project handling: SUCCESS"
        );
    }

    @Test
    void shouldPreventAccessToAnotherCompanyProject() {

        Company secondCompany =
                companyRepository.saveAndFlush(
                        new Company("Another Renovation Company")
                );

        Optional<ProjectDetails> result =
                projectDetailsService.getProjectDetails(
                        secondCompany.getId(),
                        project.getId()
                );

        assertTrue(result.isEmpty());

        System.out.println(
                "Cross-company project lookup rejected: SUCCESS"
        );
    }

    @Test
    void shouldReturnProjectWithoutTasks() {

        entityManager.clear();

        ProjectDetails details =
                projectDetailsService.getProjectDetails(
                        company.getId(),
                        project.getId()
                ).orElseThrow();

        assertNotNull(details.tasks());

        assertTrue(details.tasks().isEmpty());

        System.out.println(
                "Project without tasks: SUCCESS"
        );
    }

    @Test
    void shouldHandleMissingOptionalInformation() {

        Project incompleteProject =
                projectRepository.saveAndFlush(
                        new Project(
                                customer,
                                "Bathroom renovation",
                                null,
                                null,
                                null,
                                null
                        )
                );

        entityManager.clear();

        ProjectDetails details =
                projectDetailsService.getProjectDetails(
                        company.getId(),
                        incompleteProject.getId()
                ).orElseThrow();

        assertNull(details.budget());

        assertNull(details.location());

        assertNull(details.timeline());

        assertNull(details.materials());

        assertEquals(
                "Bathroom renovation",
                details.projectType()
        );

        System.out.println(
                "Optional project information: SUCCESS"
        );
    }
}
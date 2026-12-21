package com.aibusiness.repository;
import jakarta.persistence.EntityManager;
import com.aibusiness.entity.Company;
import com.aibusiness.entity.Customer;
import com.aibusiness.entity.Project;
import com.aibusiness.entity.ProjectStatus;
import jakarta.persistence.PersistenceContext;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ProjectRepositoryTest {

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @PersistenceContext
    private EntityManager entityManager;

    private Company company;
    private Customer customer;

    @BeforeEach
    void setUp() {

        company = companyRepository.saveAndFlush(
                new Company("Warsaw Renovations")
        );

        customer = customerRepository.saveAndFlush(
                new Customer(
                        company,
                        "Sarah",
                        "sarah@example.com",
                        null
                )
        );
    }

    private Project createKitchenProject() {

        return new Project(
                customer,
                "Kitchen renovation",
                "$15,000",
                "Warsaw",
                "March",
                "Oak cabinets"
        );
    }

    @Test
    void shouldSaveAndRetrieveProject() {

        Project project = createKitchenProject();

        Project savedProject =
                projectRepository.saveAndFlush(project);

        assertNotNull(savedProject.getId());

        entityManager.clear();

        Project retrievedProject =
                projectRepository.findById(
                        savedProject.getId()
                ).orElseThrow();

        assertEquals(
                "Kitchen renovation",
                retrievedProject.getProjectType()
        );

        assertEquals(
                "$15,000",
                retrievedProject.getBudget()
        );

        assertEquals(
                "Warsaw",
                retrievedProject.getLocation()
        );

        assertEquals(
                "March",
                retrievedProject.getTimeline()
        );

        assertEquals(
                "Oak cabinets",
                retrievedProject.getMaterials()
        );

        assertEquals(
                ProjectStatus.NEW,
                retrievedProject.getStatus()
        );

        assertEquals(
                customer.getId(),
                retrievedProject.getCustomer().getId()
        );

        assertEquals(
                company.getId(),
                retrievedProject.getCompany().getId()
        );

        assertNotNull(retrievedProject.getCreatedAt());
        assertNotNull(retrievedProject.getUpdatedAt());

        System.out.println(
                "\n===== PROJECT DATABASE TEST ====="
        );

        System.out.println(
                "Project ID: " + retrievedProject.getId()
        );

        System.out.println(
                "Company: "
                        + retrievedProject.getCompany().getName()
        );

        System.out.println(
                "Customer: "
                        + retrievedProject.getCustomer().getName()
        );

        System.out.println(
                "Project: " + retrievedProject.getProjectType()
        );

        System.out.println(
                "Budget: " + retrievedProject.getBudget()
        );

        System.out.println(
                "Location: " + retrievedProject.getLocation()
        );

        System.out.println(
                "Timeline: " + retrievedProject.getTimeline()
        );

        System.out.println(
                "Materials: " + retrievedProject.getMaterials()
        );

        System.out.println(
                "Status: " + retrievedProject.getStatus()
        );

        System.out.println("Result: SUCCESS");

        System.out.println(
                "=================================\n"
        );
    }

    @Test
    void shouldAllowMultipleProjectsForOneCustomer() {

        Project kitchen = createKitchenProject();

        Project bathroom = new Project(
                customer,
                "Bathroom renovation",
                "$8,000",
                "Warsaw",
                "June",
                "Ceramic tiles"
        );

        projectRepository.saveAndFlush(kitchen);
        projectRepository.saveAndFlush(bathroom);

        entityManager.clear();

        List<Project> projects =
                projectRepository.findAllByCompany_IdAndCustomer_Id(
                        company.getId(),
                        customer.getId()
                );

        assertEquals(2, projects.size());

        assertTrue(
                projects.stream().anyMatch(
                        p -> "Kitchen renovation"
                                .equals(p.getProjectType())
                )
        );

        assertTrue(
                projects.stream().anyMatch(
                        p -> "Bathroom renovation"
                                .equals(p.getProjectType())
                )
        );

        System.out.println(
                "\nMultiple projects per customer: SUCCESS"
        );

        System.out.println(
                "Total projects: " + projects.size()
        );
    }

    @Test
    void shouldUpdateProjectStatus() {

        Project savedProject =
                projectRepository.saveAndFlush(
                        createKitchenProject()
                );

        entityManager.clear();

        Project project =
                projectRepository.findById(
                        savedProject.getId()
                ).orElseThrow();

        assertEquals(
                ProjectStatus.NEW,
                project.getStatus()
        );

        project.setStatus(ProjectStatus.CONTACTED);

        projectRepository.saveAndFlush(project);

        entityManager.clear();

        Project updatedProject =
                projectRepository.findById(
                        savedProject.getId()
                ).orElseThrow();

        assertEquals(
                ProjectStatus.CONTACTED,
                updatedProject.getStatus()
        );

        assertNotNull(updatedProject.getUpdatedAt());

        System.out.println(
                "\nProject status update: SUCCESS"
        );

        System.out.println(
                "Previous status: NEW"
        );

        System.out.println(
                "Current status: "
                        + updatedProject.getStatus()
        );
    }

    @Test
    void shouldOnlyReturnProjectsForRequestedCompany() {

        Company secondCompany =
                companyRepository.saveAndFlush(
                        new Company("Premium Renovations")
                );

        Project project =
                projectRepository.saveAndFlush(
                        createKitchenProject()
                );

        entityManager.clear();

        assertTrue(
                projectRepository.findByIdAndCompany_Id(
                        project.getId(),
                        company.getId()
                ).isPresent()
        );

        assertTrue(
                projectRepository.findByIdAndCompany_Id(
                        project.getId(),
                        secondCompany.getId()
                ).isEmpty()
        );

        assertEquals(
                0L,
                projectRepository.countByCompany_Id(
                        secondCompany.getId()
                )
        );

        System.out.println(
                "\nCompany-specific project queries: SUCCESS"
        );
    }

    @Test
    void shouldAllowUndecidedBudget() {

        Project project = new Project(
                customer,
                "Kitchen renovation",
                null,
                "Warsaw",
                null,
                null
        );

        Project savedProject =
                projectRepository.saveAndFlush(project);

        entityManager.clear();

        Project retrievedProject =
                projectRepository.findById(
                        savedProject.getId()
                ).orElseThrow();

        assertNull(retrievedProject.getBudget());
        assertNull(retrievedProject.getTimeline());
        assertNull(retrievedProject.getMaterials());

        assertEquals(
                ProjectStatus.NEW,
                retrievedProject.getStatus()
        );

        System.out.println(
                "\nUndecided budget handling: SUCCESS"
        );
    }

    @Test
    void shouldCountNewProjects() {

        projectRepository.saveAndFlush(
                createKitchenProject()
        );

        long newProjects =
                projectRepository.countByCompany_IdAndStatus(
                        company.getId(),
                        ProjectStatus.NEW
                );

        assertEquals(1L, newProjects);

        System.out.println(
                "\nDashboard project counting: SUCCESS"
        );
    }

    @Test
    void shouldRejectEmptyProjectType() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Project(
                        customer,
                        "   ",
                        "$10,000",
                        "Warsaw",
                        null,
                        null
                )
        );
    }
}
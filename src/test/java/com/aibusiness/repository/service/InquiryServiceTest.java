package com.aibusiness.service;

import com.aibusiness.LeadDraft;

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

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(InquiryService.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class InquiryServiceTest {

    @Autowired
    private InquiryService inquiryService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private RenovationTaskRepository taskRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    private Company createCompany() {

        return companyRepository.saveAndFlush(
                new Company("Warsaw Renovations")
        );
    }

    private LeadDraft createCompleteInquiry() {

        return new LeadDraft(
                "Sarah",
                "$15,000",
                "Kitchen renovation",
                "Warsaw",
                "March",
                "Oak cabinets",
                "sarah@example.com",
                null,
                List.of(
                        "Replace the cabinets",
                        "Repaint the walls",
                        "Install ceramic flooring"
                )
        );
    }

    @Test
    void shouldSaveCompleteInquiry() {

        Company company = createCompany();

        LeadDraft draft = createCompleteInquiry();

        UUID projectId = inquiryService.saveInquiry(
                company.getId(),
                draft
        );

        assertNotNull(projectId);

        entityManager.clear();

        Project project = projectRepository
                .findByIdAndCompany_Id(
                        projectId,
                        company.getId()
                )
                .orElseThrow();

        Customer customer = project.getCustomer();

        assertEquals("Sarah", customer.getName());

        assertEquals(
                "sarah@example.com",
                customer.getEmail()
        );

        assertEquals(
                "Kitchen renovation",
                project.getProjectType()
        );

        assertEquals("$15,000", project.getBudget());

        assertEquals("Warsaw", project.getLocation());

        assertEquals("March", project.getTimeline());

        assertEquals("Oak cabinets", project.getMaterials());

        assertEquals(ProjectStatus.NEW, project.getStatus());

        assertEquals(
                company.getId(),
                customer.getCompany().getId()
        );

        List<RenovationTask> tasks =
                taskRepository
                        .findAllByCompany_IdAndProject_IdOrderByPositionAsc(
                                company.getId(),
                                projectId
                        );

        assertEquals(3, tasks.size());

        assertEquals(
                "Replace the cabinets",
                tasks.get(0).getDescription()
        );

        assertEquals(
                "Repaint the walls",
                tasks.get(1).getDescription()
        );

        assertEquals(
                "Install ceramic flooring",
                tasks.get(2).getDescription()
        );

        for (int i = 0; i < tasks.size(); i++) {

            RenovationTask task = tasks.get(i);

            assertEquals(i + 1, task.getPosition());

            assertEquals(
                    TaskStatus.REQUESTED,
                    task.getStatus()
            );

            assertEquals(
                    projectId,
                    task.getProject().getId()
            );
        }

        assertEquals(
                1L,
                customerRepository.countByCompany_Id(
                        company.getId()
                )
        );

        assertEquals(
                1L,
                projectRepository.countByCompany_Id(
                        company.getId()
                )
        );

        System.out.println(
                "\n===== COMPLETE INQUIRY TEST ====="
        );

        System.out.println(
                "Company: " + project.getCompany().getName()
        );

        System.out.println(
                "Customer: " + customer.getName()
        );

        System.out.println(
                "Project ID: " + projectId
        );

        System.out.println(
                "Project: " + project.getProjectType()
        );

        System.out.println(
                "Budget: " + project.getBudget()
        );

        System.out.println(
                "Location: " + project.getLocation()
        );

        System.out.println(
                "Timeline: " + project.getTimeline()
        );

        System.out.println(
                "Materials: " + project.getMaterials()
        );

        System.out.println("\nRenovation tasks:");

        for (RenovationTask task : tasks) {

            System.out.println(
                    task.getPosition()
                            + ". "
                            + task.getDescription()
            );
        }

        System.out.println("\nResult: SUCCESS");

        System.out.println(
                "=================================\n"
        );
    }

    @Test
    void shouldAcceptUndecidedBudget() {

        Company company = createCompany();

        LeadDraft draft = new LeadDraft(
                "Ahmed",
                null,
                "Bathroom renovation",
                "Warsaw",
                null,
                null,
                "ahmed@example.com",
                null,
                List.of("Replace the bathtub")
        );

        UUID projectId = inquiryService.saveInquiry(
                company.getId(),
                draft
        );

        entityManager.clear();

        Project project = projectRepository
                .findById(projectId)
                .orElseThrow();

        assertNull(project.getBudget());

        assertEquals(
                "Bathroom renovation",
                project.getProjectType()
        );

        assertEquals(
                "Ahmed",
                project.getCustomer().getName()
        );

        System.out.println(
                "\nUndecided budget: SUCCESS"
        );
    }

    @Test
    void shouldAcceptInquiryWithoutTasks() {

        Company company = createCompany();

        LeadDraft draft = new LeadDraft(
                "Alex",
                "$10,000",
                "Kitchen renovation",
                null,
                null,
                null,
                null,
                "123456789",
                List.of()
        );

        UUID projectId = inquiryService.saveInquiry(
                company.getId(),
                draft
        );

        assertNotNull(projectId);

        assertEquals(
                0L,
                taskRepository
                        .countByCompany_IdAndProject_Id(
                                company.getId(),
                                projectId
                        )
        );

        assertEquals(
                1L,
                projectRepository.countByCompany_Id(
                        company.getId()
                )
        );

        System.out.println(
                "\nEmpty task list: SUCCESS"
        );
    }

    @Test
    void shouldRejectUnknownCompany() {

        UUID unknownCompanyId = UUID.randomUUID();

        LeadDraft draft = createCompleteInquiry();

        assertThrows(
                IllegalArgumentException.class,
                () -> inquiryService.saveInquiry(
                        unknownCompanyId,
                        draft
                )
        );

        System.out.println(
                "\nUnknown company rejection: SUCCESS"
        );
    }

    @Test
    void shouldRejectMissingContactDetails() {

        Company company = createCompany();

        LeadDraft draft = new LeadDraft(
                "Sarah",
                "$15,000",
                "Kitchen renovation",
                "Warsaw",
                "March",
                "Oak cabinets",
                null,
                null,
                List.of("Replace the cabinets")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> inquiryService.saveInquiry(
                        company.getId(),
                        draft
                )
        );

        System.out.println(
                "\nMissing contact rejection: SUCCESS"
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackWhenTaskIsInvalid() {

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        UUID companyId = transaction.execute(status -> {

            Company company = createCompany();

            LeadDraft draft = new LeadDraft(
                    "Sarah",
                    "$15,000",
                    "Kitchen renovation",
                    "Warsaw",
                    "March",
                    "Oak cabinets",
                    "sarah@example.com",
                    null,
                    List.of(
                            "Replace the cabinets",
                            "   "
                    )
            );

            IllegalArgumentException exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> inquiryService.saveInquiry(
                                    company.getId(),
                                    draft
                            )
                    );

            assertEquals(
                    "Task description is required.",
                    exception.getMessage()
            );

            assertTrue(
                    status.isRollbackOnly(),
                    "The service should mark the transaction for rollback."
            );

            status.setRollbackOnly();

            return company.getId();
        });

        assertNotNull(companyId);

        assertFalse(
                companyRepository.existsById(companyId)
        );

        assertEquals(
                0L,
                customerRepository.countByCompany_Id(companyId)
        );

        assertEquals(
                0L,
                projectRepository.countByCompany_Id(companyId)
        );

        System.out.println(
                "\n===== TRANSACTION ROLLBACK TEST ====="
        );

        System.out.println("Invalid task detected: SUCCESS");

        System.out.println("Remaining customers: 0");

        System.out.println("Remaining projects: 0");

        System.out.println("Rollback: SUCCESS");

        System.out.println(
                "=====================================\n"
        );
    }
}
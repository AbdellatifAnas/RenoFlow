package com.aibusiness.repository;

import com.aibusiness.entity.Company;
import com.aibusiness.entity.Customer;
import com.aibusiness.entity.Project;
import com.aibusiness.entity.RenovationTask;
import com.aibusiness.entity.TaskStatus;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class RenovationTaskRepositoryTest {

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

        project = projectRepository.saveAndFlush(
                new Project(
                        customer,
                        "Kitchen renovation",
                        "$15,000",
                        "Warsaw",
                        "March",
                        "Oak cabinets"
                )
        );
    }

    private RenovationTask createTask(
            String description,
            int position
    ) {

        return new RenovationTask(
                project,
                description,
                position
        );
    }

    @Test
    void shouldSaveAndRetrieveTask() {

        RenovationTask task = createTask(
                "Replace the cabinets",
                1
        );

        RenovationTask savedTask =
                taskRepository.saveAndFlush(task);

        entityManager.clear();

        RenovationTask retrievedTask =
                taskRepository.findById(
                        savedTask.getId()
                ).orElseThrow();

        assertNotNull(retrievedTask.getId());

        assertEquals(
                "Replace the cabinets",
                retrievedTask.getDescription()
        );

        assertEquals(1, retrievedTask.getPosition());

        assertEquals(
                TaskStatus.REQUESTED,
                retrievedTask.getStatus()
        );

        assertEquals(
                company.getId(),
                retrievedTask.getCompany().getId()
        );

        assertEquals(
                project.getId(),
                retrievedTask.getProject().getId()
        );

        assertNotNull(retrievedTask.getCreatedAt());
        assertNotNull(retrievedTask.getUpdatedAt());

        System.out.println(
                "\n===== RENOVATION TASK TEST ====="
        );

        System.out.println(
                "Company: " + retrievedTask.getCompany().getName()
        );

        System.out.println(
                "Customer: "
                        + retrievedTask.getProject()
                        .getCustomer().getName()
        );

        System.out.println(
                "Project: "
                        + retrievedTask.getProject().getProjectType()
        );

        System.out.println(
                "Task: " + retrievedTask.getDescription()
        );

        System.out.println(
                "Status: " + retrievedTask.getStatus()
        );

        System.out.println("Result: SUCCESS");

        System.out.println(
                "================================\n"
        );
    }

    @Test
    void shouldRetrieveTasksInCorrectOrder() {

        taskRepository.saveAndFlush(
                createTask("Install ceramic flooring", 3)
        );

        taskRepository.saveAndFlush(
                createTask("Replace the cabinets", 1)
        );

        taskRepository.saveAndFlush(
                createTask("Repaint the walls", 2)
        );

        entityManager.clear();

        List<RenovationTask> tasks =
                taskRepository
                        .findAllByCompany_IdAndProject_IdOrderByPositionAsc(
                                company.getId(),
                                project.getId()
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

        System.out.println(
                "\n===== TASK ORDERING TEST ====="
        );

        for (RenovationTask task : tasks) {

            System.out.println(
                    task.getPosition()
                            + ". "
                            + task.getDescription()
            );
        }

        System.out.println("Ordering: SUCCESS");
    }

    @Test
    void shouldUpdateTaskStatus() {

        RenovationTask savedTask =
                taskRepository.saveAndFlush(
                        createTask("Replace the cabinets", 1)
                );

        entityManager.clear();

        RenovationTask task =
                taskRepository.findById(
                        savedTask.getId()
                ).orElseThrow();

        task.setStatus(TaskStatus.COMPLETED);

        taskRepository.saveAndFlush(task);

        entityManager.clear();

        RenovationTask updatedTask =
                taskRepository.findById(
                        savedTask.getId()
                ).orElseThrow();

        assertEquals(
                TaskStatus.COMPLETED,
                updatedTask.getStatus()
        );

        System.out.println(
                "\nTask status update: SUCCESS"
        );
    }

    @Test
    void shouldCountCompletedTasks() {

        RenovationTask first =
                createTask("Replace the cabinets", 1);

        RenovationTask second =
                createTask("Repaint the walls", 2);

        RenovationTask third =
                createTask("Install ceramic flooring", 3);

        first.setStatus(TaskStatus.COMPLETED);
        second.setStatus(TaskStatus.COMPLETED);

        taskRepository.saveAllAndFlush(
                List.of(first, second, third)
        );

        entityManager.clear();

        long totalTasks =
                taskRepository.countByCompany_IdAndProject_Id(
                        company.getId(),
                        project.getId()
                );

        long completedTasks =
                taskRepository
                        .countByCompany_IdAndProject_IdAndStatus(
                                company.getId(),
                                project.getId(),
                                TaskStatus.COMPLETED
                        );

        assertEquals(3L, totalTasks);
        assertEquals(2L, completedTasks);

        double progress =
                completedTasks * 100.0 / totalTasks;

        assertEquals(66.67, progress, 0.01);

        System.out.println(
                "\n===== PROJECT PROGRESS TEST ====="
        );

        System.out.println("Total tasks: " + totalTasks);

        System.out.println(
                "Completed tasks: " + completedTasks
        );

        System.out.printf(
                "Progress: %.2f%%%n",
                progress
        );
    }

    @Test
    void shouldRejectEmptyTaskDescription() {

        assertThrows(
                IllegalArgumentException.class,
                () -> createTask("    ", 1)
        );
    }

    @Test
    void shouldRejectInvalidTaskPosition() {

        assertThrows(
                IllegalArgumentException.class,
                () -> createTask("Replace cabinets", 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> createTask("Replace cabinets", -1)
        );
    }

    @Test
    void shouldRejectDuplicateTaskPositions() {

        taskRepository.saveAndFlush(
                createTask("Replace the cabinets", 1)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> taskRepository.saveAndFlush(
                        createTask("Repaint the walls", 1)
                )
        );
    }

    @Test
    void shouldOnlyReturnTasksForRequestedCompany() {

        Company secondCompany =
                companyRepository.saveAndFlush(
                        new Company("Premium Renovations")
                );

        RenovationTask task =
                taskRepository.saveAndFlush(
                        createTask("Replace the cabinets", 1)
                );

        entityManager.clear();

        assertTrue(
                taskRepository.findByIdAndCompany_Id(
                        task.getId(),
                        company.getId()
                ).isPresent()
        );

        assertTrue(
                taskRepository.findByIdAndCompany_Id(
                        task.getId(),
                        secondCompany.getId()
                ).isEmpty()
        );

        assertEquals(
                0L,
                taskRepository.countByCompany_IdAndProject_Id(
                        secondCompany.getId(),
                        project.getId()
                )
        );

        System.out.println(
                "\nCompany-specific task queries: SUCCESS"
        );
    }
}
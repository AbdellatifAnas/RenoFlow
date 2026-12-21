package com.aibusiness.service;

import com.aibusiness.LeadDraft;

import com.aibusiness.entity.Company;
import com.aibusiness.entity.Customer;
import com.aibusiness.entity.Project;
import com.aibusiness.entity.RenovationTask;

import com.aibusiness.repository.CompanyRepository;
import com.aibusiness.repository.CustomerRepository;
import com.aibusiness.repository.ProjectRepository;
import com.aibusiness.repository.RenovationTaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class InquiryService {

    private final CompanyRepository companyRepository;

    private final CustomerRepository customerRepository;

    private final ProjectRepository projectRepository;

    private final RenovationTaskRepository taskRepository;

    public InquiryService(
            CompanyRepository companyRepository,
            CustomerRepository customerRepository,
            ProjectRepository projectRepository,
            RenovationTaskRepository taskRepository
    ) {

        this.companyRepository = companyRepository;
        this.customerRepository = customerRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    @Transactional
    public UUID saveInquiry(
            UUID companyId,
            LeadDraft draft
    ) {

        Objects.requireNonNull(
                companyId,
                "Company ID is required."
        );

        Objects.requireNonNull(
                draft,
                "Inquiry information is required."
        );

        Company company = companyRepository
                .findById(companyId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Company does not exist."
                        )
                );

        // Step 1: Create the customer

        Customer customer = new Customer(
                company,
                draft.name(),
                draft.email(),
                draft.phone()
        );

        Customer savedCustomer =
                customerRepository.save(customer);

        // Step 2: Create the renovation project

        Project project = new Project(
                savedCustomer,
                draft.project(),
                draft.budget(),
                draft.location(),
                draft.timeline(),
                draft.materials()
        );

        Project savedProject =
                projectRepository.save(project);

        // Step 3: Create renovation tasks

        List<RenovationTask> renovationTasks =
                new ArrayList<>();

        List<String> descriptions =
                draft.tasks() == null
                        ? List.of()
                        : draft.tasks();

        int position = 1;

        for (String description : descriptions) {

            RenovationTask task = new RenovationTask(
                    savedProject,
                    description,
                    position
            );

            renovationTasks.add(task);

            position++;
        }

        // Step 4: Save all renovation tasks

        if (!renovationTasks.isEmpty()) {

            taskRepository.saveAll(renovationTasks);
        }

        // Step 5: Send pending changes to PostgreSQL

        projectRepository.flush();

        // Step 6: Return the project reference ID

        return savedProject.getId();
    }
}
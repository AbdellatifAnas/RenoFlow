package com.aibusiness.service;

import com.aibusiness.dto.InquirySummary;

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

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(DashboardService.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class InquirySummaryTest {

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

    private Project createInquiry(
            Company owner,
            String customerName,
            String projectType,
            String budget
    ) {

        Customer customer =
                customerRepository.saveAndFlush(
                        new Customer(
                                owner,
                                customerName,
                                customerName.toLowerCase()
                                        + "@example.com",
                                null
                        )
                );

        return projectRepository.saveAndFlush(
                new Project(
                        customer,
                        projectType,
                        budget,
                        "Warsaw",
                        "March",
                        null
                )
        );
    }

    @Test
    void shouldRetrieveCustomerInquiry() {

        Project project = createInquiry(
                company,
                "Sarah",
                "Kitchen renovation",
                "$15,000"
        );

        entityManager.clear();

        List<InquirySummary> inquiries =
                dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        10
                );

        assertEquals(1, inquiries.size());

        InquirySummary inquiry = inquiries.get(0);

        assertEquals(project.getId(), inquiry.projectId());
        assertEquals("Sarah", inquiry.customerName());
        assertEquals("Kitchen renovation", inquiry.projectType());
        assertEquals("$15,000", inquiry.budget());
        assertEquals("Warsaw", inquiry.location());
        assertEquals("March", inquiry.timeline());
        assertEquals(ProjectStatus.NEW, inquiry.status());

        assertNotNull(inquiry.createdAt());

        System.out.println(
                "\n===== INQUIRY RETRIEVAL TEST ====="
        );

        System.out.println(
                "Customer: " + inquiry.customerName()
        );

        System.out.println(
                "Project: " + inquiry.projectType()
        );

        System.out.println(
                "Budget: " + inquiry.budget()
        );

        System.out.println(
                "Status: " + inquiry.status()
        );

        System.out.println("Result: SUCCESS");

        System.out.println(
                "==================================\n"
        );
    }

    @Test
    void shouldReturnEmptyListForNewCompany() {

        List<InquirySummary> inquiries =
                dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        10
                );

        assertTrue(inquiries.isEmpty());

        System.out.println(
                "Empty inquiry list: SUCCESS"
        );
    }

    @Test
    void shouldSeparateCompanyInquiries() {

        Company secondCompany =
                companyRepository.saveAndFlush(
                        new Company("Premium Renovations")
                );

        createInquiry(
                company,
                "Sarah",
                "Kitchen renovation",
                "$15,000"
        );

        createInquiry(
                secondCompany,
                "Daniel",
                "Bathroom renovation",
                "$12,000"
        );

        entityManager.clear();

        List<InquirySummary> firstCompanyInquiries =
                dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        10
                );

        List<InquirySummary> secondCompanyInquiries =
                dashboardService.getRecentInquiries(
                        secondCompany.getId(),
                        0,
                        10
                );

        assertEquals(1, firstCompanyInquiries.size());
        assertEquals(1, secondCompanyInquiries.size());

        assertEquals(
                "Sarah",
                firstCompanyInquiries.get(0).customerName()
        );

        assertEquals(
                "Daniel",
                secondCompanyInquiries.get(0).customerName()
        );

        System.out.println(
                "Company inquiry separation: SUCCESS"
        );
    }

    @Test
    void shouldSupportPagination() {

        createInquiry(
                company,
                "Sarah",
                "Kitchen renovation",
                "$15,000"
        );

        createInquiry(
                company,
                "Daniel",
                "Bathroom renovation",
                "$12,000"
        );

        createInquiry(
                company,
                "Michael",
                "Living room renovation",
                "$20,000"
        );

        entityManager.clear();

        List<InquirySummary> firstPage =
                dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        2
                );

        List<InquirySummary> secondPage =
                dashboardService.getRecentInquiries(
                        company.getId(),
                        1,
                        2
                );

        assertEquals(2, firstPage.size());

        assertEquals(1, secondPage.size());

        assertTrue(
                firstPage.stream().noneMatch(
                        inquiry -> inquiry.projectId().equals(
                                secondPage.get(0).projectId()
                        )
                )
        );

        System.out.println(
                "\n===== PAGINATION TEST ====="
        );

        System.out.println(
                "First page: " + firstPage.size()
        );

        System.out.println(
                "Second page: " + secondPage.size()
        );

        System.out.println("Pagination: SUCCESS");
    }

    @Test
    void shouldRejectNegativePageNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> dashboardService.getRecentInquiries(
                        company.getId(),
                        -1,
                        10
                )
        );
    }

    @Test
    void shouldRejectInvalidPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        0
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        101
                )
        );
    }

    @Test
    void shouldAcceptInquiryWithoutBudget() {

        createInquiry(
                company,
                "Alex",
                "Kitchen renovation",
                null
        );

        entityManager.clear();

        List<InquirySummary> inquiries =
                dashboardService.getRecentInquiries(
                        company.getId(),
                        0,
                        10
                );

        assertEquals(1, inquiries.size());

        assertNull(inquiries.get(0).budget());

        System.out.println(
                "Undecided budget retrieval: SUCCESS"
        );
    }
}
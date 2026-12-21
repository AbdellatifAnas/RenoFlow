package com.aibusiness.repository;

import com.aibusiness.entity.Customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository
        extends JpaRepository<Customer, UUID> {

    List<Customer> findAllByCompany_Id(UUID companyId);

    Optional<Customer> findByIdAndCompany_Id(
            UUID customerId,
            UUID companyId
    );

    long countByCompany_Id(UUID companyId);
}
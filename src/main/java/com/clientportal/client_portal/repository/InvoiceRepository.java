
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    // Fetch invoices belonging to a specific client
    List<Invoice> findByClientId(Long clientId);

    // Fetch one invoice only if it belongs to the specified client
    Optional<Invoice> findByIdAndClientId(Long id, Long clientId);
}

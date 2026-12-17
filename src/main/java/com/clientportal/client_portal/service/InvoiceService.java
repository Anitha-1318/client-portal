
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.Invoice;
import com.clientportal.client_portal.repository.InvoiceRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;

    public InvoiceService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    // ADMIN ONLY: Create or update invoice
    @PreAuthorize("hasRole('ADMIN')")
    public Invoice saveInvoice(Invoice invoice) {
        return invoiceRepository.save(invoice);
    }

    // ADMIN ONLY: View all invoices
    @PreAuthorize("hasRole('ADMIN')")
    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAll();
    }

    // ADMIN ONLY: Find invoice by ID
    @PreAuthorize("hasRole('ADMIN')")
    public Optional<Invoice> getInvoiceById(Long id) {
        return invoiceRepository.findById(id);
    }

    // ADMIN AND CLIENT: View invoices belonging to a client
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENT')")
    public List<Invoice> getInvoicesByClientId(Long clientId) {
        return invoiceRepository.findByClientId(clientId);
    }

    // CLIENT ONLY: Find invoice only if it belongs to that client
    @PreAuthorize("hasRole('CLIENT')")
    public Optional<Invoice> getInvoiceByIdForClient(
            Long invoiceId, Long clientId) {

        return invoiceRepository.findByIdAndClientId(invoiceId, clientId);
    }

    // ADMIN ONLY: Delete invoice
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteInvoice(Long id) {
        invoiceRepository.deleteById(id);
    }
}

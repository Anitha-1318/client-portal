
package com.clientportal.client_portal.service;

import com.clientportal.client_portal.entity.InvoiceItem;
import com.clientportal.client_portal.repository.InvoiceItemRepository;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InvoiceItemService {

    private final InvoiceItemRepository invoiceItemRepository;

    public InvoiceItemService(InvoiceItemRepository invoiceItemRepository) {
        this.invoiceItemRepository = invoiceItemRepository;
    }

    // ADMIN ONLY: Save invoice items
    @PreAuthorize("hasRole('ADMIN')")
    public InvoiceItem saveItem(InvoiceItem item) {
        return invoiceItemRepository.save(item);
    }

    // ADMIN ONLY: Get all items for an invoice
    @PreAuthorize("hasRole('ADMIN')")
    public List<InvoiceItem> getItemsByInvoice(Long invoiceId) {
        return invoiceItemRepository.findByInvoiceId(invoiceId);
    }

    // CLIENT ONLY: Get items only for their own invoice
    @PreAuthorize("hasRole('CLIENT')")
    public List<InvoiceItem> getItemsByInvoiceForClient(
            Long invoiceId, Long clientId) {
        return invoiceItemRepository.findByInvoiceIdAndClientId(
                invoiceId, clientId);
    }

    // ADMIN ONLY: Delete invoice items
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteItemsByInvoice(Long invoiceId) {
        invoiceItemRepository.deleteByInvoiceId(invoiceId);
    }
}

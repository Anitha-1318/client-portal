
package com.clientportal.client_portal.repository;

import com.clientportal.client_portal.entity.InvoiceItem;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, Long> {

    // ADMIN: Get all items belonging to an invoice
    List<InvoiceItem> findByInvoiceId(Long invoiceId);

    // CLIENT: Get items only if the invoice belongs to that client
    @Query("SELECT item FROM InvoiceItem item, Invoice invoice " +
           "WHERE item.invoiceId = invoice.id " +
           "AND invoice.id = :invoiceId " +
           "AND invoice.clientId = :clientId")
    List<InvoiceItem> findByInvoiceIdAndClientId(
            @Param("invoiceId") Long invoiceId,
            @Param("clientId") Long clientId
    );

    // ADMIN: Delete invoice items
    void deleteByInvoiceId(Long invoiceId);
}

package com.clientportal.client_portal.controller;

import com.clientportal.client_portal.entity.Client;
import com.clientportal.client_portal.entity.Invoice;
import com.clientportal.client_portal.entity.InvoiceItem;
import com.clientportal.client_portal.entity.Project;
import com.clientportal.client_portal.entity.User;

import com.clientportal.client_portal.repository.ClientRepository;
import com.clientportal.client_portal.repository.UserRepository;

import com.clientportal.client_portal.service.InvoiceService;
import com.clientportal.client_portal.service.InvoiceItemService;
import com.clientportal.client_portal.service.ProjectService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

@Controller
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final InvoiceItemService invoiceItemService;
    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    public InvoiceController(
            InvoiceService invoiceService,
            InvoiceItemService invoiceItemService,
            ProjectService projectService,
            UserRepository userRepository,
            ClientRepository clientRepository) {

        this.invoiceService = invoiceService;
        this.invoiceItemService = invoiceItemService;
        this.projectService = projectService;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
    }

    // Get the currently logged-in client's database ID
    private Long getCurrentClientId(Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Client client = clientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Client profile not found"));

        return client.getId();
    }

    // Check whether the logged-in user is Admin
    private boolean isAdmin(Authentication authentication) {

        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    // Add the correct profile information to the page
    private void addProfileAttributes(
            Model model,
            Authentication authentication,
            boolean admin) {

        if (admin) {
            model.addAttribute("profileName", "Administrator");
            model.addAttribute("profileInitial", "A");
            return;
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Client client = clientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Client profile not found"));

        String profileName = user.getName();

        if (profileName == null || profileName.isBlank()) {
            profileName = client.getContactPerson();
        }

        if (profileName == null || profileName.isBlank()) {
            profileName = client.getCompanyName();
        }

        if (profileName == null || profileName.isBlank()) {
            profileName = "Client";
        }

        model.addAttribute("profileName", profileName);
        model.addAttribute(
                "profileInitial",
                profileName.substring(0, 1).toUpperCase());
    }

    // VIEW INVOICES
    @GetMapping("/invoices")
    public String viewInvoices(
            Model model,
            Authentication authentication) {

        boolean admin = isAdmin(authentication);

        if (admin) {
            model.addAttribute("invoices", invoiceService.getAllInvoices());
            model.addAttribute("projects", projectService.getAllProjects());
        } else {
            Long clientId = getCurrentClientId(authentication);

            model.addAttribute(
                    "invoices",
                    invoiceService.getInvoicesByClientId(clientId));
        }

        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "invoices");
        addProfileAttributes(model, authentication, admin);

        return "invoices";
    }

    // ADMIN ONLY: SHOW ADD INVOICE FORM
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/invoices/add")
    public String showInvoiceForm(
            Model model,
            Authentication authentication) {

        model.addAttribute("invoice", new Invoice());
        model.addAttribute("projects", projectService.getAllProjects());
        model.addAttribute("activePage", "invoices");
        addProfileAttributes(model, authentication, true);

        return "invoice-form";
    }

    // ADMIN ONLY: CREATE INVOICE
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/invoices/save")
    public String saveInvoice(
            @ModelAttribute Invoice invoice,

            @RequestParam(value = "itemDescription", required = false)
            List<String> descriptions,

            @RequestParam(value = "quantity", required = false)
            List<Integer> quantities,

            @RequestParam(value = "rate", required = false)
            List<Double> rates,

            RedirectAttributes redirectAttributes) {

        try {

            if (invoice.getProjectId() == null ||
                    invoice.getInvoiceNumber() == null ||
                    invoice.getInvoiceNumber().isBlank() ||
                    invoice.getDueDate() == null) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Please fill all required invoice details.");

                return "redirect:/invoices/add";
            }

            Project project = projectService
                    .getProjectById(invoice.getProjectId())
                    .orElse(null);

            if (project == null || project.getClientId() == null) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Please select a valid project with an assigned client.");

                return "redirect:/invoices/add";
            }

            // Never trust clientId submitted through the form
            invoice.setClientId(project.getClientId());

            // This endpoint creates invoices, not updates existing IDs
            invoice.setId(null);

            if (descriptions == null ||
                    quantities == null ||
                    rates == null) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Please add at least one invoice item.");

                return "redirect:/invoices/add";
            }

            double grandTotal = 0;
            List<InvoiceItem> items = new ArrayList<>();

            for (int i = 0; i < descriptions.size(); i++) {

                if (i >= quantities.size() || i >= rates.size()) {
                    continue;
                }

                String description = descriptions.get(i);
                Integer quantity = quantities.get(i);
                Double rate = rates.get(i);

                if (description == null ||
                        description.isBlank() ||
                        quantity == null ||
                        quantity <= 0 ||
                        rate == null ||
                        !Double.isFinite(rate) ||
                        rate < 0) {

                    continue;
                }

                double total = quantity * rate;

                if (!Double.isFinite(total)) {
                    continue;
                }

                grandTotal += total;

                InvoiceItem item = new InvoiceItem();
                item.setDescription(description);
                item.setQuantity(quantity);
                item.setRate(rate);
                item.setTotal(total);

                items.add(item);
            }

            if (!Double.isFinite(grandTotal) ||
                    grandTotal <= 0 ||
                    items.isEmpty()) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Add at least one valid invoice item.");

                return "redirect:/invoices/add";
            }

            invoice.setAmount(grandTotal);

            if (invoice.getStatus() == null ||
                    invoice.getStatus().isBlank()) {
                invoice.setStatus("Pending");
            }

            Invoice savedInvoice = invoiceService.saveInvoice(invoice);

            for (InvoiceItem item : items) {
                item.setInvoiceId(savedInvoice.getId());
                invoiceItemService.saveItem(item);
            }

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Invoice created successfully!");

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Unable to create invoice. Please check the details and try again.");

            return "redirect:/invoices/add";
        }

        return "redirect:/invoices";
    }

    // VIEW INVOICE DETAILS
    @GetMapping("/invoices/view/{id}")
    public String viewInvoiceDetails(
            @PathVariable Long id,
            Model model,
            Authentication authentication) {

        boolean admin = isAdmin(authentication);
        Invoice invoice;
        Long clientId = null;

        if (admin) {

            invoice = invoiceService.getInvoiceById(id)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Invoice not found"));

        } else {

            clientId = getCurrentClientId(authentication);

            invoice = invoiceService
                    .getInvoiceByIdForClient(id, clientId)
                    .orElseThrow(() ->
                            new IllegalArgumentException("Invoice not found"));
        }

        // Load invoice items only after verifying invoice ownership
        model.addAttribute("invoice", invoice);

        if (admin) {

            model.addAttribute(
                    "items",
                    invoiceItemService.getItemsByInvoice(id));

        } else {

            model.addAttribute(
                    "items",
                    invoiceItemService.getItemsByInvoiceForClient(id, clientId));
        }

        model.addAttribute("isAdmin", admin);
        model.addAttribute("activePage", "invoices");

        addProfileAttributes(model, authentication, admin);

        return "invoice-details";
    }

    // ADMIN ONLY: DELETE INVOICE
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/invoices/delete/{id}")
    public String deleteInvoice(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        if (invoiceService.getInvoiceById(id).isPresent()) {

            invoiceItemService.deleteItemsByInvoice(id);
            invoiceService.deleteInvoice(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Invoice deleted successfully!");

        } else {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Invoice not found.");
        }

        return "redirect:/invoices";
    }
}
package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.response.report.*;
import com.example.SpringBoot_BE.service.EmployeePayrollPdfService;
import com.example.SpringBoot_BE.service.MonthlyRevenuePdfService;
import com.example.SpringBoot_BE.service.ProductReportPdfService;
import com.example.SpringBoot_BE.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ADMIN')")
public class ReportController {

    private final ReportService reportService;
    private final MonthlyRevenuePdfService monthlyRevenuePdfService;
    private final ProductReportPdfService productReportPdfService;
    private final EmployeePayrollPdfService employeePayrollPdfService;

    // 📊 Overview
    @GetMapping("/overview")
    public ResponseEntity<OverviewResponse> getOverview() {
        return ResponseEntity.ok(reportService.getOverview());
    }

    // 💰 Revenue Summary (this month vs last month)
    @GetMapping("/revenue/summary")
    public ResponseEntity<RevenueSummaryResponse> getRevenueSummary() {
        return ResponseEntity.ok(reportService.getRevenueSummary());
    }

    // 👥 Customer Summary (this month vs last month)
    @GetMapping("/customers/summary")
    public ResponseEntity<CustomerSummaryResponse> getCustomerSummary() {
        return ResponseEntity.ok(reportService.getCustomerSummary());
    }

    // 📈 Revenue Trend (last 6 months)
    @GetMapping("/revenue/trend")
    public ResponseEntity<List<TrendResponse>> getRevenueTrend() {
        return ResponseEntity.ok(reportService.getRevenueTrend());
    }

    // 📈 Customer Trend (last 6 months)
    @GetMapping("/customers/trend")
    public ResponseEntity<List<TrendResponse>> getCustomerTrend() {
        return ResponseEntity.ok(reportService.getCustomerTrend());
    }

    // 🏅 Top 5 Products Monthly
    @GetMapping("/products/top-monthly")
    public ResponseEntity<List<TopProductResponse>> getTopProductsMonthly() {
        return ResponseEntity.ok(reportService.getTopProductsMonthly());
    }

    // ⭐ Top 3 Employees Monthly (total hours) – dùng cho dashboard
    @GetMapping("/employees/top-monthly")
    public ResponseEntity<List<TopEmployeeResponse>> getTopEmployeesMonthly(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year
    ) {
        return ResponseEntity.ok(reportService.getTopEmployeesMonthly(month, year));
    }

    // 🧾 Export Monthly Revenue Report as PDF (dashboard PDF hiện tại)
    @GetMapping("/monthly-revenue/pdf")
    public ResponseEntity<byte[]> exportMonthlyRevenuePdf(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year
    ) {
        byte[] pdfBytes = monthlyRevenuePdfService.generateMonthlyRevenuePdf(month, year);

        int m = (month != null) ? month : java.time.LocalDate.now().getMonthValue();
        int y = (year != null) ? year : java.time.LocalDate.now().getYear();

        String fileName = String.format("monthly-revenue-%02d-%d.pdf", m, y);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(pdfBytes);
    }

    // 📦 Export Product Sales Report (Monthly) as PDF
    @GetMapping("/products/monthly/pdf")
    public ResponseEntity<byte[]> exportProductMonthlyPdf(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year
    ) {
        byte[] pdfBytes = productReportPdfService.generateProductMonthlyPdf(month, year);

        int m = (month != null) ? month : java.time.LocalDate.now().getMonthValue();
        int y = (year != null) ? year : java.time.LocalDate.now().getYear();

        String fileName = String.format("product-report-%02d-%d.pdf", m, y);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(pdfBytes);
    }

    // 👥 Export Employee Attendance & Payroll Report (Monthly) as PDF
    @GetMapping("/employees/payroll/monthly/pdf")
    public ResponseEntity<byte[]> exportEmployeePayrollMonthlyPdf(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year
    ) {
        byte[] pdfBytes = employeePayrollPdfService.generateEmployeePayrollMonthlyPdf(month, year);

        int m = (month != null) ? month : java.time.LocalDate.now().getMonthValue();
        int y = (year != null) ? year : java.time.LocalDate.now().getYear();

        String fileName = String.format("employee-payroll-%02d-%d.pdf", m, y);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(pdfBytes);
    }
}

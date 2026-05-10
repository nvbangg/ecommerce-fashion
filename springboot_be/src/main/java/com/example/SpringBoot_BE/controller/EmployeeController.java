package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.employee.EmployeeRequest;
import com.example.SpringBoot_BE.dto.response.employee.EmployeeResponse;
import com.example.SpringBoot_BE.dto.response.employee.EmployeeDetailResponse;
import com.example.SpringBoot_BE.dto.response.attendance.AttendanceResponse;
import com.example.SpringBoot_BE.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    // 👥 GET all employees (ADMIN only)
    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Page<EmployeeResponse>> getAllEmployees(@RequestParam(required = false) String keyword, Pageable pageable) {
        return ResponseEntity.ok(employeeService.getAllEmployees(keyword, pageable));
    }

    // ➕ CREATE new employee (ADMIN only)
    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EmployeeResponse> createEmployee(@RequestBody EmployeeRequest newEmployee) {
        EmployeeResponse created = employeeService.createEmployee(newEmployee);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // ♻️ UPDATE employee (ADMIN only)
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EmployeeResponse> updateEmployee(@PathVariable String id, @RequestBody EmployeeRequest updates) {
        return ResponseEntity.ok(employeeService.updateEmployee(id, updates));
    }

    // 🗑️ DELETE employee (ADMIN only)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> deleteEmployee(@PathVariable String id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }

    // 📊 GET work detail of an employee (ADMIN only)
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<EmployeeDetailResponse> getWorkDetail(@PathVariable String id,
                                                                @RequestParam int month,
                                                                @RequestParam int year) {
        return ResponseEntity.ok(employeeService.getWorkDetail(id, month, year));
    }

    // ⏱️ EMPLOYEE check-in (EMPLOYEE only)
    @PostMapping("/check-in")
    @PreAuthorize("hasAuthority('EMPLOYEE')")
    public ResponseEntity<AttendanceResponse> checkIn() {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ResponseEntity.ok(employeeService.checkIn(userId));
    }

    // ⏲️ EMPLOYEE check-out (EMPLOYEE only)
    @PostMapping("/check-out")
    @PreAuthorize("hasAuthority('EMPLOYEE')")
    public ResponseEntity<AttendanceResponse> checkOut() {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ResponseEntity.ok(employeeService.checkOut(userId));
    }
}

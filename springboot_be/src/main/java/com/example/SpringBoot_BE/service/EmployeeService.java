package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.response.attendance.AttendanceResponse;
import com.example.SpringBoot_BE.dto.request.employee.EmployeeRequest;
import com.example.SpringBoot_BE.dto.response.employee.EmployeeDetailResponse;
import com.example.SpringBoot_BE.dto.response.employee.EmployeeResponse;
import com.example.SpringBoot_BE.model.Role;
import com.example.SpringBoot_BE.model.User;
import com.example.SpringBoot_BE.repository.RoleRepository;
import com.example.SpringBoot_BE.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class EmployeeService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final AttendanceService attendanceService;

    // =====================================================
    // 📋 Lấy danh sách nhân viên
    // =====================================================
    public Page<EmployeeResponse> getAllEmployees(String keyword, Pageable pageable) {
        Role employeeRole = getEmployeeRole();

        Page<User> employees;
        if (keyword != null && !keyword.isEmpty()) {
            employees = userRepo.findByRoleIdAndEmailContainingIgnoreCaseOrRoleIdAndFullNameContainingIgnoreCaseOrderByCreatedAtDesc(
                    employeeRole.getId(), keyword,
                    employeeRole.getId(), keyword,
                    pageable
            );
        } else {
            employees = userRepo.findByRoleIdOrderByCreatedAtDesc(employeeRole.getId(), pageable);
        }

        return employees.map(this::toEmployeeResponse);
    }

    // =====================================================
    // ➕ Thêm nhân viên
    // =====================================================
    public EmployeeResponse createEmployee(EmployeeRequest req) {
        Role role = getEmployeeRole();

        User employee = User.builder()
                .fullName(req.getFullName())
                .email(req.getEmail())
                .password(passwordEncoder.encode(req.getPassword()))
                .hourlyRate(req.getHourlyRate())
                .roleId(role.getId())
                .build();

        User saved = userRepo.save(employee);
        return toEmployeeResponse(saved);
    }

    // =====================================================
    // ✏️ Cập nhật nhân viên
    // =====================================================
    public EmployeeResponse updateEmployee(String userIdHex, EmployeeRequest req) {
        ObjectId userId = new ObjectId(userIdHex);
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        user.setHourlyRate(req.getHourlyRate());
        User updated = userRepo.save(user);
        return toEmployeeResponse(updated);
    }

    // =====================================================
    // ❌ Xóa nhân viên
    // =====================================================
    public void deleteEmployee(String userIdHex) {
        ObjectId id = new ObjectId(userIdHex);
        User user = userRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        userRepo.delete(user);
    }

    // =====================================================
    // 🕒 Check-in / Check-out (gọi AttendanceService)
    // =====================================================
    public AttendanceResponse checkIn(String userIdHex) {
        return attendanceService.checkIn(userIdHex);
    }

    public AttendanceResponse checkOut(String userIdHex) {
        return attendanceService.checkOut(userIdHex);
    }

    // =====================================================
    // 📊 Thống kê công làm việc theo tháng
    // =====================================================
    public EmployeeDetailResponse getWorkDetail(String userIdHex, int month, int year) {
        List<AttendanceResponse> attendances = attendanceService.getAttendance(userIdHex, month, year);

        double totalHours = attendances.stream()
                .mapToDouble(a -> a.getWorkingHours() != null ? a.getWorkingHours() : 0.0)
                .sum();

        double totalSalary = attendances.stream()
                .mapToDouble(a -> a.getSalary() != null ? a.getSalary() : 0.0)
                .sum();

        return EmployeeDetailResponse.builder()
                .employeeId(userIdHex)
                .month(month)
                .year(year)
                .totalHours(totalHours)
                .totalSalary(totalSalary)
                .attendances(attendances)
                .build();
    }

    // =====================================================
    // 🧱 Helper
    // =====================================================
    private EmployeeResponse toEmployeeResponse(User user) {
        return EmployeeResponse.builder()
                .id(user.getId().toHexString())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .hourlyRate(user.getHourlyRate())
                .build();
    }

    private Role getEmployeeRole() {
        return roleRepo.findByName("EMPLOYEE")
                .orElseThrow(() -> new RuntimeException("Role 'EMPLOYEE' not found"));
    }
}

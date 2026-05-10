package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.response.attendance.AttendanceResponse;
import com.example.SpringBoot_BE.model.Attendance;
import com.example.SpringBoot_BE.model.User;
import com.example.SpringBoot_BE.repository.AttendanceRepository;
import com.example.SpringBoot_BE.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepo;
    private final UserRepository userRepo;

    // =====================================================
    // 🟢 Check-in
    // =====================================================
    public AttendanceResponse checkIn(String userIdHex) {
        User user = findUserById(userIdHex);

        Attendance att = Attendance.builder()
                .userId(user.getId())
                .checkInTime(LocalDateTime.now())
                .build();

        attendanceRepo.save(att);
        return toResponse(att);
    }

    // =====================================================
    // 🔵 Check-out
    // =====================================================
    public AttendanceResponse checkOut(String userIdHex) {
        User user = findUserById(userIdHex);

        Attendance att = attendanceRepo
                .findFirstByUserIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(user.getId())
                .orElseThrow(() -> new RuntimeException("No check-in found"));

        att.setCheckOutTime(LocalDateTime.now());

        double hours = Duration.between(att.getCheckInTime(), att.getCheckOutTime()).toMinutes() / 60.0;
        att.setWorkingHours(hours);
        att.setSalary(hours * (user.getHourlyRate() != null ? user.getHourlyRate() : 0.0));

        attendanceRepo.save(att);
        return toResponse(att);
    }

    // =====================================================
    // 📅 Lấy danh sách chấm công theo tháng/năm
    // =====================================================
    public List<AttendanceResponse> getAttendance(String userIdHex, int month, int year) {
        ObjectId userId = new ObjectId(userIdHex);

        LocalDateTime start = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(year, month, YearMonth.of(year, month).lengthOfMonth(), 23, 59);

        return attendanceRepo.findByUserIdAndCheckInTimeBetween(userId, start, end)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================================
    // 🧱 Helpers
    // =====================================================
    private AttendanceResponse toResponse(Attendance att) {
        return AttendanceResponse.builder()
                .id(att.getId().toHexString())
                .checkInTime(att.getCheckInTime())
                .checkOutTime(att.getCheckOutTime())
                .workingHours(att.getWorkingHours())
                .salary(att.getSalary())
                .build();
    }

    private User findUserById(String userIdHex) {
        ObjectId userId = new ObjectId(userIdHex);
        return userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}

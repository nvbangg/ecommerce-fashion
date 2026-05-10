package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.Attendance;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends MongoRepository<Attendance, ObjectId> {
    Optional<Attendance> findFirstByUserIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(ObjectId userId);

    List<Attendance> findByUserIdAndCheckInTimeBetween(ObjectId userId, LocalDateTime start, LocalDateTime end);
}

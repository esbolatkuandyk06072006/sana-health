package com.sana.health.repository;

import com.sana.health.entity.Appointment;
import com.sana.health.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(Long patientId);
    List<Appointment> findByDoctorIdOrderByAppointmentDateAscStartTimeAsc(Long doctorId);
    List<Appointment> findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(Long doctorId, LocalDate date);
    List<Appointment> findByAppointmentDateAndStatusInOrderByQueueNumberAscStartTimeAsc(LocalDate date, Collection<AppointmentStatus> statuses);

    @Query("""
        SELECT COUNT(a) > 0 FROM Appointment a
        WHERE a.doctor.id = :doctorId
          AND a.appointmentDate = :date
          AND a.startTime = :startTime
          AND a.status <> com.sana.health.entity.AppointmentStatus.CANCELLED
    """)
    boolean existsActiveSlot(@Param("doctorId") Long doctorId,
                             @Param("date") LocalDate date,
                             @Param("startTime") LocalTime startTime);

    @Query("SELECT COALESCE(MAX(a.queueNumber), 0) FROM Appointment a WHERE a.appointmentDate = :date")
    Integer findMaxQueueNumberForDate(@Param("date") LocalDate date);

    long countByStatus(AppointmentStatus status);
}

package com.hms.domain;

import java.time.LocalDate;
import java.util.UUID;
 
public class MedicalRecord {
  private final String id;
  private final String appointmentId;
  private final String patientId;
  private final String doctorId;
  private LocalDate visitDate;
  private String symptoms;
  private String diagnosis;

  public MedicalRecord(String appointmentId, String patientId, String doctorId, LocalDate visitDate, String symptoms, String diagnosis) {
    this(
        UUID.randomUUID().toString().substring(0, 8),
        appointmentId,
        patientId,
        doctorId,
        visitDate,
        symptoms,
        diagnosis
      );
  }

  public MedicalRecord(String id, String appointmentId, String patientId, String doctorId, LocalDate visitDate, String symptoms, String diagnosis) {
    this.id = DomainException.requireNonBlank(id, "Medical record ID is required.");
    this.appointmentId = DomainException.requireNonBlank(appointmentId, "Appointment ID is required.");
    this.patientId = DomainException.requireNonBlank(patientId, "Patient ID is required.");
    this.doctorId = DomainException.requireNonBlank(doctorId, "Doctor ID is required.");
    this.visitDate = DomainException.requireNonNull(visitDate, "Visit date is required.");
    this.symptoms = DomainException.requireNonBlank(symptoms, "Patient symptoms cannot be empty.");
    this.diagnosis = DomainException.requireNonBlank(diagnosis, "Patient diagnosis cannot be empty.");
  }

  public void updateConsultationDetails(String newSymptoms, String newDiagnosis, LocalDate newVisitDate) {
    this.symptoms = DomainException.requireNonBlank(newSymptoms, "Updated symptoms cannot be empty.");
    this.diagnosis = DomainException.requireNonBlank(newDiagnosis, "Updated diagnosis cannot be empty.");
    this.visitDate = DomainException.requireNonNull(newVisitDate, "Updated visit date is required.");
  }

  public String getId() {
    return id;
  }

  public String getAppointmentId() {
    return appointmentId;
  }

  public String getDoctorId() {
    return doctorId;
  }

  public String getPatientId() {
    return patientId;
  }

  public LocalDate getVisitDate() {
    return visitDate;
  }

  public String getSymptoms() {
    return symptoms;
  }

  public String getDiagnosis() {
    return diagnosis;
  }
  
  @Override
  public String toString() {
    return "MedicalRecord{" +
        "id='" + id + '\'' +
        ", appointmentId='" + appointmentId + '\'' +
        ", patientId='" + patientId + '\'' +
        ", doctorId='" + doctorId + '\'' +
        ", visitDate=" + visitDate +
        ", symptoms='" + symptoms + '\'' +
        ", diagnosis='" + diagnosis + '\'' +
        '}';
  }
  
}

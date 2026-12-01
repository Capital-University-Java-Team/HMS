package app.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;
import app.domain.*;

public class MedicalRecord {
  private final String id;
  private final String patientId;
  private String doctorId;
  private LocalDateTime visitDate;
  private String symptoms;
  private String diagnosis;

  public MedicalRecord(String patientId, String doctorIds, LocalDateTime visitDate, String symptoms, String diagnosis) {
    this.id = UUID.randomUUID().toString().substring(0, 8);
    this.patientId = DomainException.requireNonBlank(patientId, "Enter patient id you stuped");
    this.doctorId = DomainException.requireNonBlank(doctorIds, "Enter doctor ids you stuped");
    this.visitDate = DomainException.requireNonNull(visitDate, "Enter visit date you stuped");

    // Those for now but later will will be more than just one symptam string andone
    // diagnosis
    this.symptoms = DomainException.requireNonBlank(symptoms, "Enter patient symptoms you stuped");
    this.diagnosis = DomainException.requireNonBlank(diagnosis, "Enter patient diagnosis you stuped");
  }

  public MedicalRecord(String id, String patientId, String doctorIds, LocalDateTime visitDate, String symptoms, String diagnosis) {
    this.id = DomainException.requireNonBlank(id, "Enter medical record id you stuped");
    this.patientId = DomainException.requireNonBlank(patientId, "Enter patient id you stuped");
    this.doctorId = DomainException.requireNonBlank(doctorIds, "Enter doctor ids you stuped");
    this.visitDate = DomainException.requireNonNull(visitDate, "Enter visit date you stuped");
    this.symptoms = DomainException.requireNonBlank(symptoms, "Enter patient symptoms you stuped");
    this.diagnosis = DomainException.requireNonBlank(diagnosis, "Enter patient diagnosis you stuped");
  }

  public void updateConsultation(String editorDoctorId, String newSymptoms, String newDiagnosis, LocalDateTime newVisitDate){
    this.symptoms = DomainException.requireNonBlank(newSymptoms, "Enter patient newSymptoms you stuped");
    this.diagnosis = DomainException.requireNonBlank(newDiagnosis, "Enter patient newDiagnosis you stuped");
    this.doctorId = DomainException.requireNonBlank(editorDoctorId, "Enter patient editorDoctorId you stuped");
    this.visitDate = DomainException.requireNonNull(newVisitDate, "Enter patient newVisitDate you stuped");
  }


  public String getId(){
    return id;
  }
  public String getDoctorId(){
    return doctorId;
  }
  public String getPatientId(){
    return patientId;
  }
  public LocalDateTime getVisitDate(){
    return visitDate;
  }
  public String getSymptoms(){
    return symptoms;
  }
  public String getDiagnosis(){
    return diagnosis;
  }
}

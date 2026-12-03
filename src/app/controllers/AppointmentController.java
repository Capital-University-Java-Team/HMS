package app.controllers;


import app.domain.*;
import app.storage.AppointmentRepository;
import app.storage.UserRepository;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public class AppointmentController {

    private final User currentUser;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final Clock clock;
    
    private String statusMessage = "";
    private boolean isError = false ; 
    
    
    AppointmentController(User currentUser, AppointmentRepository appointmentRepository, UserRepository userRepository, Clock clock){
        
        this.currentUser = DomainException.requireNonNull(currentUser, "Current user is required.");

        this.appointmentRepository = DomainException.requireNonNull(appointmentRepository, "Appointment repository is required.");

        this.userRepository = DomainException.requireNonNull(userRepository, "User repository is required.");

        this.clock = DomainException.requireNonNull(clock, "Clock is required.");
    }
    
    
    public String getStatusMessage(){
        return statusMessage;
    }
    
    public boolean isError() {
        return isError;
    } 
    
    
    private void succeed(String message) {
        this.statusMessage = message ;
        this.isError = false ;
    }
    
    private void fail(String message) {
        this.statusMessage = message ;
        this.isError = true ;
    }
    //Check if user can manage a doctor's schedule
    public boolean canManageDoctorSchedule (String targetDoctorId) {
        
        if (currentUser.getRole() == Role.PATIENT) {
            return false ;
        }
        
        if (currentUser.getRole() == Role.DOCTOR) {
            return targetDoctorId != null && targetDoctorId.equals(currentUser.getId());
        }
        
        return currentUser.getRole() == Role.ADMIN || currentUser.getRole() == Role.EMPLOYEE;
    }
    
    
    
    public void scheduleNewAppointment(Doctor doctor, Patient patient, LocalDate date, Integer hour){
        
        try {
            DomainException.requireNonNull(doctor , "Doctor is required");
            DomainException.requireNonNull(patient , "Patient is required");
            
            //Check permissions
            if (!canManageDoctorSchedule(doctor.getId())){
                throw new DomainException("You are not allowed to manage this doctor's schudeule.");
            }
            
            LocalDateTime requestedTime = validateDateTime(date , hour);
            
            //Load existing doctor appointments
            List<Appointment> existingAppointments = appointmentRepository.findByDoctorId(doctor.getId());
            doctor.loadAppointments(existingAppointments);
            
            Appointment newAppointment = new Appointment(patient.getId() , doctor.getId(),requestedTime);
            
            doctor.addNewAppointment(newAppointment);
            
            appointmentRepository.save(newAppointment);
            
            succeed("Appointment scheduled successfully.");
        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }
    
    
    private LocalDateTime validateDateTime (LocalDate date , Integer hour) {
        
        DomainException.requireNonNull(date, "Appointment date is required.");
        DomainException.requireNonNull(hour, "Appointment hour is required.");
        
        if (hour < 0 || hour > 23) {
            throw new DomainException ("Appointment hour must be between 0 and 23");
        }
        
        LocalDateTime requestedTime = date.atTime(hour, 0);
        if (requestedTime.isBefore(LocalDateTime.now(clock))){
            throw new DomainException ("Appointment date and time cannot be in the past");
        }
        return requestedTime;
    }
    
    
    public void rescheduleAppointment(Appointment selected , LocalDate newDate , Integer newHour){
        
        try {
            DomainException.requireNonNull(selected, "Appointment is required.");

            if (!canManageDoctorSchedule(selected.getDoctorId())) {
                throw new DomainException("You are not allowed to manage this doctor's schedule");
            }

            LocalDateTime newDateTime = validateDateTime(newDate, newHour);

            //Check for scheduling conflicts
            List<Appointment> doctorAppointment = appointmentRepository.findByDoctorId(selected.getDoctorId());
            boolean hasConflict = doctorAppointment.stream().anyMatch(appointment -> appointment.getStatus() == AppointmentStatus.SCHEDULED && !Objects.equals(appointment.getId(), selected.getId()) && appointment.getDateTime().equals(newDateTime));

            if (hasConflict) {
                throw new DomainException("Doctor already has a sheduled appointment at this time.");
            }

            //Update appointment time
            selected.reschedule(newDateTime);

            //save change
            appointmentRepository.save(selected);

            succeed("Appointment rescheduled successfully.");

        } catch (DomainException e) {
            fail(e.getMessage());
        }
    }
    
    public void completeAppointment (Appointment selected) {
        
        try {
            if (currentUser.getRole() != Role.DOCTOR) {
                throw new DomainException("Only doctors can complete appointments.");
            }
            
            DomainException.requireNonNull(selected , "Appointment is required.");
            
            if (!selected.getDoctorId().equals(currentUser.getId())){
                throw new DomainException("You can only complete your own appointments.");
            }
            
            selected.complete();
            
            appointmentRepository.save(selected);
            
            succeed("Appointment completed successfully.");
        } catch (DomainException e){
            fail(e.getMessage());
        }
    }
    
    
    public void cancelAppointment(Appointment selected) {
        
        try {
            DomainException.requireNonNull(selected, "Appointment is required");

            if (!canManageDoctorSchedule(selected.getDoctorId())) {
                throw new DomainException("You are not allowed to cancel this appointment.");
            }

            selected.cancel();

            appointmentRepository.save(selected);

            succeed("Appointment canceled successfully");
        } catch (DomainException e) {
            fail (e.getMessage());
        }
    }
    
    public List<Appointment> getDoctorConsultation(String doctorId) {
        
        //patient cannot access doctor consultations
        if (currentUser.getRole() == Role.PATIENT){
            return new ArrayList<>();
        }
        
        String targetDoctorId;
        
        //Doctors can only see their own consultations
        if (currentUser.getRole() == Role.DOCTOR){
            targetDoctorId = currentUser.getId();
        }
        else {
            if (doctorId == null || doctorId.isBlank()) {
                return new ArrayList<>();
            }
            targetDoctorId = doctorId.trim();
        }
        
        //Retrieve doctor's appointments
        List<Appointment> appointments = appointmentRepository.findByDoctorId(targetDoctorId);
        
        //Exclude canceled appointments
        return appointments.stream().filter(appointment -> appointment.getStatus() != AppointmentStatus.CANCELED).collect(Collectors.toList());
    }
}

package com.hms.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Doctor extends User {
    private String speciality;
    private String departmentId;
    private final List<Appointment> appointments = new ArrayList<>();

    public Doctor(String id, String name, String phone, String password, String speciality, String departmentId) {
        super(id, name, phone, password, Role.DOCTOR);
        this.speciality = DomainException.requireNonBlank(speciality, "Doctor speciality is required.");
        this.departmentId = departmentId;
    }

    public void addNewAppointment(Appointment newAppt) {
        DomainException.requireNonNull(newAppt, "Appointment is required.");
        if (hasActiveAppointmentAt(newAppt.getDateTime())) {
            throw new DomainException("Dr. " + getName() + " already has an appointment at " + newAppt.getDateTime() + ".");
        }
        appointments.add(newAppt);
    }

    public void assignToDepartment(Department department) {
        DomainException.requireNonNull(department, "Department is required.");
        if (!this.speciality.equalsIgnoreCase(department.getRequiredSpeciality())) {
            throw new DomainException("Speciality '" + this.speciality + "' does not match department requirement '"
                    + department.getRequiredSpeciality() + "'.");
        }
        this.departmentId = department.getId();
    }

    public void loadAppointments(List<Appointment> existing) {
        appointments.clear();
        if (existing != null) {
            appointments.addAll(existing);
        }
    }

    private boolean hasActiveAppointmentAt(LocalDateTime date) {
        for (Appointment appt : appointments) {
            if (appt.getStatus() != AppointmentStatus.CANCELED && appt.getDateTime().equals(date)) {
                return true;
            }
        }
        return false;
    }



    public String getSpeciality() { return speciality; }
    public void setSpeciality(String speciality) {
        this.speciality = DomainException.requireNonBlank(speciality, "Doctor speciality is required.");
    }
    public String getDepartmentId() { return departmentId; }
    public void setDepartmentId(String departmentId) { this.departmentId = departmentId; }
    public List<Appointment> getAppointments() { return List.copyOf(appointments); }
}


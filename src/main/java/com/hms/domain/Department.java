package com.hms.domain;

public class Department {

    private final String id;
    private String name;
    private String requiredSpeciality;

    public Department(String id, String name, String requiredSpeciality) {
        this.id = validateAndTrim(id, "id");
        this.name = validateAndTrim(name, "name");
        this.requiredSpeciality = validateAndTrim(requiredSpeciality, "requiredSpeciality");
    }

    private String validateAndTrim(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new DomainException(fieldName + " can NOT be null or blank");
        }
        return value.trim();
    }

    public String getId(){
        return id;
    }

    public String getName(){
        return name;
    }

    public String getRequiredSpeciality(){
        return requiredSpeciality;
    }

    public void update(String newName, String newSpeciality){
        String cleanName = validateAndTrim(newName, "name");
        String cleanSpeciality = validateAndTrim(newSpeciality, "requiredSpeciality");
        this.name = cleanName;
        this.requiredSpeciality = cleanSpeciality;
    }

    public boolean matchesSpecialty(String doctorSpeciality) {
        return doctorSpeciality != null
                && doctorSpeciality.trim().equalsIgnoreCase(requiredSpeciality);
    }

    @Override
    public String toString() {
        return id + " - " + name + " (Speciality: " + requiredSpeciality + ")";
    }
}


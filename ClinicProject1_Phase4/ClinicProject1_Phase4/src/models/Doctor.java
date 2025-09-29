package models;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(
    name = "doctors",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_doctor_name", columnNames = "name")
    }
)
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // اسم الطبيب إجباري وفريد
    @Column(nullable = false, length = 100, unique = true)
    private String name;

    // التخصص إجباري وبحد أقصى 20 حرف
    @Column(nullable = false, length = 20)
    private String specialty;

    // طبيب واحد يمتلك عدة مواعيد
    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Appointment> appointments = new ArrayList<>();

    public Doctor() {
    }

    public Doctor(String name, String specialty) {
        this.name = name;
        this.specialty = specialty;
    }

    // ===== Getters / Setters =====
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public List<Appointment> getAppointments() {
        return appointments;
    }

    public void setAppointments(List<Appointment> appointments) {
        this.appointments = appointments;
    }

    @Override
    public String toString() {
        return (specialty == null || specialty.isBlank()) ? name : name + " (" + specialty + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Doctor)) return false;
        Doctor that = (Doctor) o;
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

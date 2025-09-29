package models;

import jakarta.persistence.*;

@Entity
@Table(
    name = "appointments",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_doctor_slot",
            columnNames = {"doctor_id", "date", "time"}
        ),
        @UniqueConstraint(
            name = "uq_patient_slot",
            columnNames = {"patient_id", "date", "time"}
        )
    }
)
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    // التاريخ مطلوب
    @Column(nullable = false, length = 10)
    private String date; // yyyy-MM-dd

    // الوقت مطلوب
    @Column(nullable = false, length = 5)
    private String time; // HH:mm

    public Appointment() {}

    public Appointment(Patient p, Doctor d, String date, String time) {
        this.patient = p;
        this.doctor = d;
        this.date = date;
        this.time = time;
    }

    public int getId() {
        return id;
    }

    public Patient getPatient() {
        return patient;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public void setDoctor(Doctor doctor) {
        this.doctor = doctor;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public void setTime(String time) {
        this.time = time;
    }
}

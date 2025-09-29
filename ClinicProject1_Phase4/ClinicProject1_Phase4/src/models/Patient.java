package models;

import jakarta.persistence.*;

@Entity
@Table(
    name = "patients",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_patient_phone", columnNames = "phone"),
        @UniqueConstraint(name = "uq_patient_email", columnNames = "email")
    }
)
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // اسم المريض إجباري وبحد أقصى 120 حرف
    @Column(nullable = false, length = 120)
    private String name;

    // رقم الهاتف إجباري + فريد
    @Column(nullable = false, length = 40, unique = true)
    private String phone;

    // البريد الإلكتروني اختياري + فريد
    @Column(length = 120, unique = true)
    private String email;

    // ====== Getters / Setters ======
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}

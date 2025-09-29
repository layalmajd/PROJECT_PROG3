package dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import models.Appointment;
import models.Doctor;
import models.Patient;
import utils.JPAUtil;
import utils.Alerts;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class AppointmentsDAO {

    public static class AppointmentRow {
        public final int id;
        public final String patientName, doctorName, date, time;

        public AppointmentRow(int id, String patientName, String doctorName, String date, String time) {
            this.id = id;
            this.patientName = patientName;
            this.doctorName = doctorName;
            this.date = date;
            this.time = time;
        }
    }

    /** Insert new appointment */
    public boolean insert(int patientId, int doctorId, String date, String time) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            // validation: not in the past & format check
            if (!validateFuture(date, time)) {
                Alerts.warn("Validation", "Date/time cannot be in the past or invalid.");
                return false;
            }

            tx.begin();
            Patient p = em.find(Patient.class, patientId);
            Doctor d = em.find(Doctor.class, doctorId);
            if (p == null || d == null) {
                tx.rollback();
                Alerts.warn("Warning", p == null ? "Patient not found." : "Doctor not found.");
                return false;
            }

            Appointment a = new Appointment(p, d, trim(date), trim(time));
            em.persist(a);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();

            String msg = ex.getMessage();
            if (msgContains(msg, "uq_doctor_slot")) {
                Alerts.error("Error", "This doctor already has an appointment at the selected time.");
            } else if (msgContains(msg, "uq_patient_slot")) {
                Alerts.error("Error", "This patient already has an appointment at the selected time.");
            } else {
                Alerts.error("Error", "Unable to add appointment. Please try again later.");
            }
            return false;
        } finally {
            em.close();
        }
    }

    /** Update appointment */
    public boolean update(int id, int patientId, int doctorId, String date, String time) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            // validation: not in the past & format check
            if (!validateFuture(date, time)) {
                Alerts.warn("Validation", "Date/time cannot be in the past or invalid.");
                return false;
            }

            tx.begin();
            Appointment a = em.find(Appointment.class, id);
            if (a == null) {
                tx.rollback();
                Alerts.warn("Warning", "Appointment not found.");
                return false;
            }

            Patient p = em.find(Patient.class, patientId);
            Doctor d = em.find(Doctor.class, doctorId);
            if (p == null || d == null) {
                tx.rollback();
                Alerts.warn("Warning", p == null ? "Patient not found." : "Doctor not found.");
                return false;
            }

            a.setPatient(p);
            a.setDoctor(d);
            a.setDate(trim(date));
            a.setTime(trim(time));
            // merge غير ضرورية هنا لأن a مُدارة (managed)، لكن لا ضرر لو أبقيناها
            // em.merge(a);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();

            String msg = ex.getMessage();
            if (msgContains(msg, "uq_doctor_slot")) {
                Alerts.error("Error", "This doctor already has an appointment at the selected time.");
            } else if (msgContains(msg, "uq_patient_slot")) {
                Alerts.error("Error", "This patient already has an appointment at the selected time.");
            } else {
                Alerts.error("Error", "Unable to update appointment. Please try again later.");
            }
            return false;
        } finally {
            em.close();
        }
    }

    /** List all appointments (newest first) */
    public List<AppointmentRow> listAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Appointment> entities = em.createQuery(
                    "SELECT a FROM Appointment a " +
                    "JOIN FETCH a.patient " +
                    "JOIN FETCH a.doctor " +
                    "ORDER BY a.date DESC, a.time DESC", Appointment.class
            ).getResultList();

            List<AppointmentRow> list = new ArrayList<>();
            for (Appointment a : entities) {
                list.add(new AppointmentRow(
                        a.getId(),
                        a.getPatient().getName(),
                        a.getDoctor().getName(),
                        a.getDate(),
                        a.getTime()
                ));
            }
            return list;
        } finally {
            em.close();
        }
    }

    /** Delete appointment */
    public boolean delete(int id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Appointment a = em.find(Appointment.class, id);
            if (a == null) {
                tx.rollback();
                Alerts.warn("Warning", "Appointment not found.");
                return false;
            }
            em.remove(a);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            Alerts.error("Error", "Unable to delete appointment. Please try again later.");
            return false;
        } finally {
            em.close();
        }
    }

    // ===== Helpers =====
    private static boolean msgContains(String msg, String needle) {
        return msg != null && needle != null && msg.contains(needle);
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    /**
     * Validate that the input date/time are valid and not in the past.
     * date: yyyy-MM-dd, time: HH:mm
     */
    private static boolean validateFuture(String date, String time) {
        if (date == null || time == null) return false;
        String d = date.trim();
        String t = time.trim();
        if (d.isEmpty() || t.isEmpty()) return false;

        try {
            // parse
            LocalDate ld = LocalDate.parse(d, DateTimeFormatter.ISO_LOCAL_DATE);
            LocalTime lt = LocalTime.parse(t, DateTimeFormatter.ofPattern("HH:mm"));

            LocalDate today = LocalDate.now();
            LocalTime now = LocalTime.now();

            // past date
            if (ld.isBefore(today)) return false;
            // same day but time already passed (<= to block the current minute as well)
            if (ld.isEqual(today) && (lt.isBefore(now) || lt.equals(now))) return false;

            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
    
    // dao/AppointmentsDAO.java
public int countByPatient(int patientId) {
    var em = utils.JPAUtil.getEntityManager();
    try {
        Long c = em.createQuery(
            "SELECT COUNT(a) FROM Appointment a WHERE a.patient.id = :pid", Long.class
        ).setParameter("pid", patientId).getSingleResult();
        return c.intValue();
    } finally {
        em.close();
    }
}
public int countByDoctor(int doctorId) {
    var em = utils.JPAUtil.getEntityManager();
    try {
        Long c = em.createQuery(
            "SELECT COUNT(a) FROM Appointment a WHERE a.doctor.id = :did",
            Long.class
        ).setParameter("did", doctorId).getSingleResult();
        return c.intValue();
    } finally {
        em.close();
    }
}

}

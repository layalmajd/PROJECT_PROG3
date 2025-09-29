package dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import models.Patient;
import utils.JPAUtil;
import utils.Alerts;

import java.util.ArrayList;
import java.util.List;

public class PatientsDAO {

    // Lightweight row for TableView binding
    public static class PatientRow {
        public final int id;
        public final String name;
        public final String phone;
        public final String email; // may be null

        public PatientRow(int id, String name, String phone, String email) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.email = email;
        }
    }

    /** List all patients (DESC by id) */
    public List<PatientRow> listAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Patient> q = em.createQuery(
                    "select p from Patient p order by p.id desc", Patient.class);
            List<Patient> entities = q.getResultList();
            List<PatientRow> rows = new ArrayList<>(entities.size());
            for (Patient p : entities) {
                rows.add(new PatientRow(
                        safeId(p.getId()), n(p.getName()), n(p.getPhone()), n(p.getEmail())
                ));
            }
            return rows;
        } finally {
            em.close();
        }
    }

    /** Insert new patient */
    public boolean insert(String name, String phone, String email) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Patient p = new Patient();
            p.setName(trim(name));
            p.setPhone(trim(phone));
            p.setEmail(emptyToNull(email)); // allowed to be null
            em.persist(p);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();

            String msg = ex.getMessage();
            if (msgContains(msg, "uq_patient_phone")) {
                Alerts.error("Error", "Phone number already exists. Please enter a different one.");
            } else if (msgContains(msg, "uq_patient_email")) {
                Alerts.error("Error", "Email already exists. Please enter a different one.");
            } else {
                Alerts.error("Error", "An error occurred while adding the patient. Please try again later.");
            }
            return false;
        } finally {
            em.close();
        }
    }

    /** Update patient */
    public boolean update(int id, String name, String phone, String email) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Patient p = em.find(Patient.class, id);
            if (p == null) {
                tx.rollback();
                Alerts.warn("Warning", "Patient not found.");
                return false;
            }
            p.setName(trim(name));
            p.setPhone(trim(phone));
            p.setEmail(emptyToNull(email));
            tx.commit(); // dirty checking
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();

            String msg = ex.getMessage();
            if (msgContains(msg, "uq_patient_phone")) {
                Alerts.error("Error", "Phone number already exists. Please enter a different one.");
            } else if (msgContains(msg, "uq_patient_email")) {
                Alerts.error("Error", "Email already exists. Please enter a different one.");
            } else {
                Alerts.error("Error", "An error occurred while updating the patient. Please try again later.");
            }
            return false;
        } finally {
            em.close();
        }
    }

    /** Delete patient */
    public boolean delete(int id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Patient p = em.find(Patient.class, id);
            if (p == null) {
                tx.rollback();
                Alerts.warn("Warning", "Patient not found.");
                return false;
            }
            em.remove(p);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            // Likely foreign key constraint (appointments exist)
            Alerts.error("Error", "Unable to delete the patient. Make sure there are no linked appointments.");
            return false;
        } finally {
            em.close();
        }
    }

    // ====== Helpers ======
    private static boolean msgContains(String msg, String needle) {
        return msg != null && needle != null && msg.contains(needle);
    }

    private static int safeId(Integer i) {
        return i == null ? 0 : i;
    }

    private static String n(String s) {
        return s == null ? "" : s;
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    private static String emptyToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}

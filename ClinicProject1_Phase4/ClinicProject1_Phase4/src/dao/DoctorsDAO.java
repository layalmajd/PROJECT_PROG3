package dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import models.Doctor;
import utils.JPAUtil;
import utils.Alerts;

import java.util.ArrayList;
import java.util.List;

public class DoctorsDAO {

    // Lightweight row for TableView
    public static class DoctorRow {
        public final int id;
        public final String name;
        public final String specialty;

        public DoctorRow(int id, String name, String specialty) {
            this.id = id;
            this.name = name;
            this.specialty = specialty;
        }
    }

    /** Insert new doctor */
    public boolean insert(String name, String specialty) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Doctor d = new Doctor();
            d.setName(trim(name));
            d.setSpecialty(emptyToNull(specialty));
            em.persist(d);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            Alerts.error("Error", "Unable to add doctor. Please try again later.");
            return false;
        } finally {
            em.close();
        }
    }

    /** Update doctor */
    public boolean update(int id, String name, String specialty) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Doctor d = em.find(Doctor.class, id);
            if (d == null) {
                tx.rollback();
                Alerts.warn("Warning", "Doctor not found.");
                return false;
            }
            d.setName(trim(name));
            d.setSpecialty(emptyToNull(specialty));
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            Alerts.error("Error", "Unable to update doctor. Please try again later.");
            return false;
        } finally {
            em.close();
        }
    }

    /** List all doctors (DESC by id) */
    public List<DoctorRow> listAll() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Doctor> entities = em.createQuery(
                    "SELECT d FROM Doctor d ORDER BY d.id DESC", Doctor.class
            ).getResultList();

            List<DoctorRow> list = new ArrayList<>();
            for (Doctor d : entities) {
                list.add(new DoctorRow(
                        safeId(d.getId()),
                        n(d.getName()),
                        n(d.getSpecialty())
                ));
            }
            return list;
        } finally {
            em.close();
        }
    }

    /** Delete doctor */
    public boolean delete(int id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Doctor d = em.find(Doctor.class, id);
            if (d == null) {
                tx.rollback();
                Alerts.warn("Warning", "Doctor not found.");
                return false;
            }
            em.remove(d);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            // غالباً في مواعيد مرتبطة بالطبيب
            Alerts.error("Error", "Unable to delete doctor. Make sure there are no linked appointments.");
            return false;
        } finally {
            em.close();
        }
    }

    // ===== Helpers =====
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

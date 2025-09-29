package dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.NoResultException;
import models.User;
import utils.HashUtil;
import utils.JPAUtil;
import utils.Alerts;

public class UsersDAO {

    /** Check if email is already used */
    public boolean emailExists(String email) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                "SELECT COUNT(u) FROM User u WHERE u.email = :e", Long.class
            ).setParameter("e", trim(email)).getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    /**
     * Sign up a new user.
     * Returns true on success, false on validation/duplicate error.
     * Shows Alerts (English) for user-facing feedback.
     */
    public boolean signup(String first, String last, String email, String plainPassword) {
        // Basic validation
        String f = trim(first);
        String l = trim(last);
        String e = trim(email);
        String p = trim(plainPassword);

        if (isEmpty(f) || isEmpty(l) || isEmpty(e) || isEmpty(p)) {
            Alerts.warn("Validation", "All fields are required.");
            return false;
        }

        if (emailExists(e)) {
            Alerts.error("Error", "Email already exists. Please use a different email.");
            return false;
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User u = new User();
            u.setFirstName(f);
            u.setLastName(l);
            u.setEmail(e);
            u.setPasswordHash(HashUtil.md5(p)); // MD5 as required by the assignment
            em.persist(u);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            String msg = ex.getMessage();
            if (msgContains(msg, "uq_user_email") || msgContains(msg, "email")) {
                Alerts.error("Error", "Email already exists. Please use a different email.");
            } else {
                Alerts.error("Error", "Unable to sign up. Please try again later.");
            }
            return false;
        } finally {
            em.close();
        }
    }

    /**
     * Login: returns firstName if success; otherwise null.
     * (Controller can use this to show the welcome label on the dashboard.)
     */
    public String login(String email, String plainPassword) {
        String e = trim(email);
        String p = trim(plainPassword);
        if (isEmpty(e) || isEmpty(p)) return null;

        String hash = HashUtil.md5(p);
        EntityManager em = JPAUtil.getEntityManager();
        try {
            try {
                return em.createQuery(
                    "SELECT u.firstName FROM User u WHERE u.email = :e AND u.passwordHash = :h",
                    String.class
                ).setParameter("e", e)
                 .setParameter("h", hash)
                 .getSingleResult();
            } catch (NoResultException nre) {
                return null;
            }
        } finally {
            em.close();
        }
    }

    /** Fetch user by id (optional/admin usage) */
    public User findById(int id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(User.class, (long) id);
        } finally {
            em.close();
        }
    }

    /** Delete user (optional) */
    public boolean delete(int id) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User u = em.find(User.class, (long) id);
            if (u == null) {
                tx.rollback();
                Alerts.warn("Warning", "User not found.");
                return false;
            }
            em.remove(u);
            tx.commit();
            return true;
        } catch (Exception ex) {
            if (tx.isActive()) tx.rollback();
            Alerts.error("Error", "Unable to delete user. Please try again later.");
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

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }
}

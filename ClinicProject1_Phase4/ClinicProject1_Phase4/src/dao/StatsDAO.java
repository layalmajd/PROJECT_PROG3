package dao;

import jakarta.persistence.EntityManager;
import models.Patient;
import models.Doctor;
import models.Appointment;
import utils.JPAUtil;

import java.time.LocalDate;

public class StatsDAO {

    public int countPatients() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long cnt = em.createQuery("SELECT COUNT(p) FROM Patient p", Long.class)
                    .getSingleResult();
            return cnt.intValue();
        } finally {
            em.close();
        }
    }

    public int countDoctors() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long cnt = em.createQuery("SELECT COUNT(d) FROM Doctor d", Long.class)
                    .getSingleResult();
            return cnt.intValue();
        } finally {
            em.close();
        }
    }

    public int countTodayAppts() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            // عمود التاريخ مخزن كسلسلة (yyyy-MM-dd)، فنحوّل اليوم لنفس الصيغة
            String today = LocalDate.now().toString();
            Long cnt = em.createQuery(
                    "SELECT COUNT(a) FROM Appointment a WHERE a.date = :today",
                    Long.class
            ).setParameter("today", today).getSingleResult();
            return cnt.intValue();
        } finally {
            em.close();
        }
    }

    public int countUpcomingAppts() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            String today = LocalDate.now().toString();
            Long cnt = em.createQuery(
                    "SELECT COUNT(a) FROM Appointment a WHERE a.date > :today",
                    Long.class
            ).setParameter("today", today).getSingleResult();
            return cnt.intValue();
        } finally {
            em.close();
        }
    }
}

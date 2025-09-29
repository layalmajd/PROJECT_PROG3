package utils;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public final class JPAUtil {

    // مصنّع الـ EntityManager (مربوط بالـ persistence.xml)
    private static final EntityManagerFactory emf = build();

    private static EntityManagerFactory build() {
        try {
            return Persistence.createEntityManagerFactory("clinicPU");
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize EntityManagerFactory", e);
        }
    }

    // إرجاع EntityManager جديد (يستعمل في كل DAO)
    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    // إغلاق الـ Factory عند إغلاق التطبيق
    public static void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }

    // منع الإنشاء
    private JPAUtil() {
    }
}

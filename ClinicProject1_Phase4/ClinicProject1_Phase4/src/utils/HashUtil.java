package utils;

import java.security.MessageDigest;

public class HashUtil {

    // تحويل نص إلى MD5 Hash (إرجاعه كسلسلة هيكس)
    public static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(input.getBytes());

            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();

        } catch (Exception e) {
            return null;
        }
    }
}

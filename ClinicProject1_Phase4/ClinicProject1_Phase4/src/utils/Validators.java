package utils;

import java.util.regex.Pattern;

public class Validators {

    //  للتحقق من صيغة البريد الإلكتروني 
    private static final Pattern EMAIL_RX = Pattern.compile("^[\\w.+-]+@([\\w-]+\\.)+[A-Za-z]{2,}$");
    private static final Pattern PHONE_RX = Pattern.compile("^[+\\d][\\d\\s-]{7,}$");

    // التحقق من  البريد الإلكتروني
    public static boolean isEmail(String s) {
        return s != null && EMAIL_RX.matcher(s.trim()).matches();
    }

    // التحقق من  رقم الهاتف
    public static boolean isPhone(String s) {
        if (s == null) {
            return false;
        }
        String digits = s.replaceAll("\\D", "");
        return PHONE_RX.matcher(s.trim()).matches() && digits.length() >= 8 && digits.length() <= 14;
    }
}

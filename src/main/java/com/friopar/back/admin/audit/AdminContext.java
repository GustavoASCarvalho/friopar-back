package com.friopar.back.admin.audit;

public final class AdminContext {

    private static final ThreadLocal<String> CURRENT_EMAIL = new ThreadLocal<>();

    private AdminContext() {}

    public static void set(String email) {
        CURRENT_EMAIL.set(email);
    }

    public static String get() {
        return CURRENT_EMAIL.get();
    }

    public static void clear() {
        CURRENT_EMAIL.remove();
    }
}

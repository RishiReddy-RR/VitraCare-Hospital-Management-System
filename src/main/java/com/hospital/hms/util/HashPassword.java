package com.hospital.hms.util;

public final class HashPassword {
    private HashPassword() {}

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java -cp target/classes ...HashPassword <password>");
            return;
        }
        char[] password = args[0].toCharArray();
        try {
            System.out.println(PasswordHasher.hash(password));
        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }
}

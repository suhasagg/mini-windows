package com.example.miniwindows;

public final class Assertions {
    private Assertions() {}
    public static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    public static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " expected=" + expected + " actual=" + actual);
        }
    }
    public static void assertContains(String text, String needle, String message) {
        if (text == null || !text.contains(needle)) throw new AssertionError(message + " missing=" + needle + " text=" + text);
    }
}

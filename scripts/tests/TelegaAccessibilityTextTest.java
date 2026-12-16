package org.telegram.ui;
import java.util.Arrays;
class TelegaAccessibilityTextTest {
    public static void main(String[] args) {
        eq(0, TelegaAccessibilityText.findNext("Снег\nснег", "СНЕГ", -1));
        eq(5, TelegaAccessibilityText.findNext("Снег\nснег", "СНЕГ", 0));
        eq(0, TelegaAccessibilityText.findNext("Снег\nснег", "СНЕГ", 5));
        eq(1, TelegaAccessibilityText.findNext("aaa", "aa", 0));
        eq(-1, TelegaAccessibilityText.findNext("abc", "longer", -1));
        eq(-1, TelegaAccessibilityText.findNext("abc", "", -1));
        eq(-1, TelegaAccessibilityText.findNext("", "a", -1));
        arr(new int[]{3,11,2}, TelegaAccessibilityText.count("Йо 42\n😀 ABC"));
        arr(new int[]{1,3,1}, TelegaAccessibilityText.count("e\u0301x"));
        arr(new int[]{0,0,0}, TelegaAccessibilityText.count(""));
        System.out.println("10 text assertions passed");
    }
    private static void eq(int expected, int actual) {
        if (expected != actual) throw new AssertionError(expected + " != " + actual);
    }
    private static void arr(int[] expected, int[] actual) {
        if (!Arrays.equals(expected, actual)) throw new AssertionError(Arrays.toString(expected) + " != " + Arrays.toString(actual));
    }
}

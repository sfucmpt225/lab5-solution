/*
 * Name:           Reference solution
 * Student number: -
 */

/**
 * Assignment: Recursion.
 *
 * Complete the five methods marked TODO. Each one must be recursive (it calls
 * itself) and must not use loops. Do not rename the class or the methods, and
 * do not change any parameter or return type.
 */
public class Recursion {

    /**
     * Returns n! = n * (n - 1) * ... * 2 * 1. By definition, 0! = 1.
     * Assume 0 <= n <= 20.
     *
     * Examples: factorial(0) is 1, factorial(4) is 24.
     */
    public static long factorial(int n) {
        if (n == 0) {
            return 1;                          // base case: 0! = 1
        }
        return n * factorial(n - 1);           // n! = n * (n - 1)!
    }

    /**
     * Returns the sum of the digits of n. Assume n >= 0.
     *
     * Examples: sumDigits(5) is 5, sumDigits(472) is 13 (4 + 7 + 2).
     */
    public static int sumDigits(int n) {
        if (n < 10) {
            return n;                          // base case: a single digit
        }
        return n % 10 + sumDigits(n / 10);     // last digit + sum of the other digits
    }

    /**
     * Returns s with its characters in reverse order.
     * Assume s is not null (it may be the empty string "").
     *
     * Examples: reverse("cat") is "tac", reverse("") is "".
     */
    public static String reverse(String s) {
        if (s.length() == 0) {
            return "";                         // base case: nothing to reverse
        }
        return reverse(s.substring(1)) + s.charAt(0);   // reverse the rest, then add the first character
    }

    /**
     * Returns true if s reads the same forwards and backwards. Characters are
     * compared exactly, so 'A' and 'a' are different. The empty string is a
     * palindrome. Assume s is not null.
     *
     * Examples: isPalindrome("level") and isPalindrome("noon") are true,
     * isPalindrome("java") is false.
     */
    public static boolean isPalindrome(String s) {
        if (s.length() <= 1) {
            return true;                       // base cases: "" and one character
        }
        if (s.charAt(0) != s.charAt(s.length() - 1)) {
            return false;                      // the ends do not match
        }
        return isPalindrome(s.substring(1, s.length() - 1));   // check the middle
    }

    /**
     * Returns arr[start] + arr[start + 1] + ... + arr[arr.length - 1], the sum
     * of the elements from index start to the end of the array. Returns 0 if
     * start == arr.length, because then there is nothing left to add.
     * Assume arr is not null and 0 <= start <= arr.length.
     *
     * Examples, with arr = {2, 4, 6}: sumArray(arr, 0) is 12,
     * sumArray(arr, 1) is 10 and sumArray(arr, 3) is 0.
     */
    public static int sumArray(int[] arr, int start) {
        if (start == arr.length) {
            return 0;                          // base case: nothing left to add
        }
        return arr[start] + sumArray(arr, start + 1);   // this element + the sum of the rest
    }

    /**
     * Prints each example from the handout next to the answer it should give.
     * main is not marked, so add as many of your own tests as you like.
     */
    public static void main(String[] args) {
        System.out.println("factorial(0)          = " + factorial(0) + "    (should be 1)");
        System.out.println("factorial(4)          = " + factorial(4) + "    (should be 24)");

        System.out.println("sumDigits(5)          = " + sumDigits(5) + "    (should be 5)");
        System.out.println("sumDigits(472)        = " + sumDigits(472) + "    (should be 13)");

        System.out.println("reverse(\"cat\")        = \"" + reverse("cat") + "\"    (should be \"tac\")");
        System.out.println("reverse(\"\")           = \"" + reverse("") + "\"    (should be \"\")");

        System.out.println("isPalindrome(\"level\") = " + isPalindrome("level") + "    (should be true)");
        System.out.println("isPalindrome(\"noon\")  = " + isPalindrome("noon") + "    (should be true)");
        System.out.println("isPalindrome(\"java\")  = " + isPalindrome("java") + "    (should be false)");

        int[] arr = {2, 4, 6};
        System.out.println("sumArray(arr, 0)      = " + sumArray(arr, 0) + "    (should be 12)");
        System.out.println("sumArray(arr, 1)      = " + sumArray(arr, 1) + "    (should be 10)");
        System.out.println("sumArray(arr, 3)      = " + sumArray(arr, 3) + "    (should be 0)");
    }
}

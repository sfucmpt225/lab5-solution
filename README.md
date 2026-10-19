# lab5-solution
CMPT225 Lab5 Solution 

# Assignment: Recursion — Reference Solution and Autograder

> **Confidential: for instructors and markers only.** Do not give students this file or anything in `solution/`.

**Total:** 10 marks, all from automated tests (10 test cases, 1 mark each) · nothing is marked by hand, and there are no marks for style.

## Files

| File | Use |
|:--|:--|
| `ADS101_Recursion_Assignment.md` | The handout: instructions, rules and the marking rubric. Give it to students. |
| `starter/Recursion.java` | The starter file. Give it to students. |
| `grader/RecursionGrader.java` | The autograder. It has no solution code in it and runs exactly the calls listed in the handout, so you can also give it to students as a self-check. |
| `solution/Recursion.java` | The reference solution (also below). It scores 10 / 10. |

## Summary

| Method | Base case | Recursive case |
|:--|:--|:--|
| `factorial(n)` | `n == 0`: return `1` | `n * factorial(n - 1)` |
| `sumDigits(n)` | `n < 10`: return `n` | `n % 10 + sumDigits(n / 10)` |
| `reverse(s)` | `s.length() == 0`: return `""` | `reverse(s.substring(1)) + s.charAt(0)` |
| `isPalindrome(s)` | `s.length() <= 1`: return `true` | if the two ends differ, `false`; otherwise `isPalindrome(s.substring(1, s.length() - 1))` |
| `sumArray(arr, start)` | `start == arr.length`: return `0` | `arr[start] + sumArray(arr, start + 1)` |

Because `substring` copies characters, `reverse` and `isPalindrome` take O(n²) time on a string of length n. That is fine for this assignment, and it is not marked.

## `solution/Recursion.java`

```java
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

    // main is the same as in the starter file: it prints each example next to the answer it should give.
}
```

**Also accepted** (each one was checked with the grader and scores 10 / 10):

- `factorial` with the base case `n <= 1`, and `sumDigits` with the base case `n == 0` returning `0`;
- `reverse` that works from the end: `s.charAt(s.length() - 1) + reverse(s.substring(0, s.length() - 1))`;
- a recursive helper method, such as `isPalindrome(s)` returning `check(s, 0, s.length() - 1)`, where `check` calls itself;
- `isPalindrome` written as `s.equals(reverse(s))`: it relies on the recursive `reverse`, so it passes Rule 2;
- calls written as `Recursion.factorial(n - 1)`, and loops in `main`.

## Autograding

### Requirements

A JDK, version 11 or newer. The grader uses the JDK's own compiler, so there is nothing else to install. It was tested on JDK 11 and JDK 21.

### Grade one file

```bash
cd grader
javac RecursionGrader.java
java RecursionGrader ../solution/Recursion.java     # should end with "Total: 10 / 10"
java RecursionGrader path/to/Recursion.java
```

This report is for a submission whose `factorial` stops at `n == 1` and whose `reverse` has no base case for `""`:

```text
Assignment: Recursion - autograder report
Submission: submissions/adoe/Recursion.java

Rule 2 (recursion, no loops): OK

Test  Method        What it checks                          Result
   1  factorial     base case and small n                   FAIL  0
          factorial(0): threw StackOverflowError at line 25 (in factorial): infinite recursion? Check that every call gets closer to a base case
   2  factorial     larger n (needs long)                   PASS  1
   3  sumDigits     one- and two-digit numbers              PASS  1
   4  sumDigits     many digits                             PASS  1
   5  reverse       length 0, 1 and 2                       FAIL  0
          reverse(""): threw StringIndexOutOfBoundsException at line 50 (in reverse): Range [1, 0) out of bounds for length 0
   6  reverse       longer strings                          PASS  1
   7  isPalindrome  odd-length strings                      PASS  1
   8  isPalindrome  even-length strings, including ""       PASS  1
   9  sumArray      nothing to add, or one element          PASS  1
  10  sumArray      longer arrays, other starts, negatives  PASS  1

Total: 8 / 10
```

### Grade a whole class

```bash
java RecursionGrader path/to/submissions/
```

```text
Grading 4 submission(s) in submissions ...
  adoe                                          8 / 10
  bchan                                         8 / 10   Rule 2 broken: reverse
  jsmith                                       10 / 10
  leekim_445566_9988776_Recursion               0 / 10   does not compile

Done. Average: 6.5 / 10
Grades:   grading-results/grades.csv
Feedback: grading-results/feedback/
```

- **What counts as a submission:** every `.java` file whose name contains `Recursion`, or that declares a class named `Recursion`, in any subfolder. Both a folder per student (`submissions/jsmith/Recursion.java`) and a flat Canvas download (`smithjohn_123456_7890123_Recursion.java`, including late `…_Recursion-1.java` resubmissions) work. `RecursionGrader.java` and macOS `__MACOSX` and `._` files are ignored. Any other `.java` file is listed as skipped at the end, so nothing is dropped silently.
- **Results** go to `grading-results/` in the folder you run the grader from:
  - `grades.csv` has one row per submission: the submission name, the file, T1 to T10, the total and short notes (does not compile, Rule 2 broken, and so on);
  - `feedback/<submission>.txt` holds each submission's full report, ready to send to the student.
- **Speed:** well under a second per submission. A test case that hits the time limit adds 3 seconds.

### What the grader handles on its own

| Situation | What happens |
|:--|:--|
| The file does not compile | 0. The report lists up to 5 compiler errors with line numbers, and says so if the class was renamed. |
| A call throws an exception, `StackOverflowError` included | That test case scores 0. The report names the call, the exception, its message and the line it came from. Grading carries on with the next call and the next test case. |
| An infinite loop, or very slow code | The test case is stopped after 3 seconds (`TIME_LIMIT_MS`) and scores 0. |
| `System.exit()`, or the code crashes the JVM | The tests run in a separate JVM. The test case that was running scores 0, and a new JVM carries on with the rest. |
| Rule 2: a loop, or no recursion | Both of that method's test cases score 0. Recursive helper methods count as recursion. Loops in `main`, or in methods the five methods never call, are ignored. Set `ENFORCE_RECURSION = false` at the top of the grader to turn this off. |
| A missing or renamed method, changed parameter types, or a method that is not `static` | Only that method's test cases fail. The report shows the expected declaration and what it found instead. |
| A changed return type, such as `int factorial` | Results are compared as numbers, so it can still pass. The report adds a note. (`factorial(20)` needs a `long`, so test 2 fails.) |
| A `package` line, or a renamed file | Ignored. |
| Debugging output, or reading from `System.in` | The output is hidden, and `System.in` is empty. |
| A method that changes the array it is given | No effect: every call gets a fresh copy of the array. |
| A compiled `Recursion.class` in the grader's folder | Ignored: each submission is compiled and loaded on its own. |

### Changing the tests

The ten test cases are the `TESTS` table near the top of `RecursionGrader.java`:

```java
test("factorial", "base case and small n",
        call(0).returns(1L),
        call(1).returns(1L),
        call(2).returns(2L)),
```

Each `test(...)` is one test case worth 1 mark, so the total is always the number of test cases. Add, remove or change calls as you like. If you do, update the Marking table in the handout too, because it tells students exactly which calls are used.

## Common mistakes

Each row was checked by seeding the mistake into the reference solution and running the grader.

| Mistake | Fails | Score |
|:--|:--:|:--:|
| `factorial` stops at `n == 1`, so `factorial(0)` recurses forever (`StackOverflowError`) | 1 | 9 |
| `factorial` returns `int`, so `factorial(20)` overflows | 2 | 9 |
| `sumDigits` returns 0 for a single digit | 3, 4 | 8 |
| `sumDigits` has no base case (`StackOverflowError`) | 3, 4 | 8 |
| `sumDigits` swaps `/` and `%`: `n / 10 + sumDigits(n % 10)` | 4 | 9 |
| `reverse` stops at length 1, so `reverse("")` throws `StringIndexOutOfBoundsException` | 5 | 9 |
| `reverse` puts the first character back in front, so it returns `s` unchanged | 5, 6 | 8 |
| `reverse` returns `null` for `""` | 5, 6 | 8 |
| `isPalindrome` has no base case for `""`, so even-length palindromes crash | 8 | 9 |
| `isPalindrome` has no base case for length 1, so odd-length strings crash | 7 | 9 |
| `isPalindrome` compares only the first and last characters, with no recursion | 7, 8 (Rule 2) | 8 |
| `sumArray` stops at `start == arr.length - 1`, so an empty array, or `start == arr.length`, throws `ArrayIndexOutOfBoundsException` | 9 | 9 |
| A method uses a loop, itself or in a helper it calls | both of its tests (Rule 2) | 8 |
| A parameter type is changed, for example `factorial(long n)` | both of its tests | 8 |
| A method is not `static` | both of its tests | 8 |
| The code calls `System.exit()` during a call | that test only | 9 |
| The class is renamed | all (does not compile, or no class `Recursion`) | 0 |
| The starter file, unchanged | all (Rule 2, and wrong values) | 0 |

The first test case of each method holds its edge cases (0, `""` and an empty array), so a wrong base case usually costs exactly one mark. Tests 7 and 8 split the two base cases of `isPalindrome` on purpose: a missing `""` case fails only test 8, and a missing length-1 case fails only test 7. The placeholder values in the starter file (`0`, `""` and `false`) pass no test case, even with Rule 2 turned off.

## Output for the reference solution

```text
Assignment: Recursion - autograder report
Submission: ../solution/Recursion.java

Rule 2 (recursion, no loops): OK

Test  Method        What it checks                          Result
   1  factorial     base case and small n                   PASS  1
   2  factorial     larger n (needs long)                   PASS  1
   3  sumDigits     one- and two-digit numbers              PASS  1
   4  sumDigits     many digits                             PASS  1
   5  reverse       length 0, 1 and 2                       PASS  1
   6  reverse       longer strings                          PASS  1
   7  isPalindrome  odd-length strings                      PASS  1
   8  isPalindrome  even-length strings, including ""       PASS  1
   9  sumArray      nothing to add, or one element          PASS  1
  10  sumArray      longer arrays, other starts, negatives  PASS  1

Total: 10 / 10
```

/*
 * RecursionGrader: the autograder for "Assignment: Recursion" (ADS101).
 *
 * 10 test cases, 1 mark each, 10 marks in total. Nothing is marked by hand and
 * there are no marks for style. The test cases are in the TESTS table below;
 * they are exactly the calls listed in the Marking table of the handout.
 *
 * Needs a JDK, version 11 or newer.
 *
 *     javac RecursionGrader.java
 *     java RecursionGrader path/to/Recursion.java    grade one file and print its report
 *     java RecursionGrader submissions/              grade every submission in a folder
 *
 * In folder mode, every .java file whose name contains "Recursion", or that
 * declares a class named Recursion, is one submission. Files can be in any
 * subfolder, so both of these layouts work:
 *
 *     submissions/jsmith/Recursion.java                      (a folder per student)
 *     submissions/smithjohn_123456_7890123_Recursion.java    (a flat Canvas download)
 *
 * Folder mode writes grading-results/grades.csv (one row per submission) and
 * grading-results/feedback/ (one report per submission, ready to send).
 *
 * What the grader does on its own:
 *   - A submission that does not compile scores 0; its report lists the errors.
 *   - A test case earns its mark only if every call in it returns the expected
 *     value within TIME_LIMIT_MS. If the student's code throws an exception
 *     (StackOverflowError included), the report shows the call, the exception,
 *     its message and the line it came from. That test case scores 0 and
 *     grading carries on with the next test case.
 *   - The tests run in a separate JVM, so not even System.exit() or an infinite
 *     loop in a submission can stop the grader.
 *   - Rule 2, if ENFORCE_RECURSION is true: a method that uses a loop, or never
 *     calls itself (directly or through a helper method), scores 0 on its test
 *     cases. Loops in main, or in methods the five methods never call, are fine.
 *   - A package line is ignored, and so is the file's name.
 *   - Anything the student's code prints is hidden.
 */

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class RecursionGrader {

    // ======================================================================
    //  Settings
    // ======================================================================

    /** Rule 2: a method that uses a loop, or never calls itself, scores 0 on its test cases. */
    static final boolean ENFORCE_RECURSION = true;

    /** Each test case must finish within this many milliseconds. */
    static final long TIME_LIMIT_MS = 3000;

    /** The class that students submit. */
    static final String CLASS_NAME = "Recursion";

    /** Folder mode writes its results here, relative to the folder the grader is run from. */
    static final Path RESULTS_DIR = Paths.get("grading-results");

    // ======================================================================
    //  The five methods that students write
    // ======================================================================

    static final Spec[] METHODS = {
        new Spec("public static long factorial(int n)",              long.class,    "factorial",    int.class),
        new Spec("public static int sumDigits(int n)",               int.class,     "sumDigits",    int.class),
        new Spec("public static String reverse(String s)",           String.class,  "reverse",      String.class),
        new Spec("public static boolean isPalindrome(String s)",     boolean.class, "isPalindrome", String.class),
        new Spec("public static int sumArray(int[] arr, int start)", int.class,     "sumArray",     int[].class, int.class),
    };

    // ======================================================================
    //  The test cases: 1 mark each, numbered 1 to 10 in this order.
    //  A test case earns its mark only if EVERY call in it returns the
    //  expected value. These are the calls in the handout's Marking table,
    //  so if you change them here, change the handout too.
    // ======================================================================

    static final TestCase[] TESTS = {
        test("factorial", "base case and small n",
                call(0).returns(1L),
                call(1).returns(1L),
                call(2).returns(2L)),
        test("factorial", "larger n (needs long)",
                call(5).returns(120L),
                call(10).returns(3628800L),
                call(20).returns(2432902008176640000L)),
        test("sumDigits", "one- and two-digit numbers",
                call(0).returns(0),
                call(7).returns(7),
                call(10).returns(1)),
        test("sumDigits", "many digits",
                call(1234).returns(10),
                call(9999).returns(36),
                call(1000000).returns(1)),
        test("reverse", "length 0, 1 and 2",
                call("").returns(""),
                call("a").returns("a"),
                call("ab").returns("ba")),
        test("reverse", "longer strings",
                call("hello").returns("olleh"),
                call("recursion").returns("noisrucer"),
                call("Hello, World!").returns("!dlroW ,olleH")),
        test("isPalindrome", "odd-length strings",
                call("a").returns(true),
                call("aba").returns(true),
                call("racecar").returns(true),
                call("abc").returns(false),
                call("abcda").returns(false)),
        test("isPalindrome", "even-length strings, including \"\"",
                call("").returns(true),
                call("aa").returns(true),
                call("abba").returns(true),
                call("ab").returns(false),
                call("abca").returns(false)),
        test("sumArray", "nothing to add, or one element",
                call(new int[]{}, 0).returns(0),
                call(new int[]{3, 1, 4}, 3).returns(0),
                call(new int[]{5}, 0).returns(5)),
        test("sumArray", "longer arrays, other starts, negatives",
                call(new int[]{3, 1, 4}, 0).returns(8),
                call(new int[]{3, 1, 4, 1, 5, 9}, 2).returns(19),
                call(new int[]{-2, 7, -5, 10}, 0).returns(10)),
    };

    // ======================================================================
    //  Main
    // ======================================================================

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals(TEST_JVM_FLAG)) {
            testJvmMain(args);          // internal: this is the separate JVM that runs the tests
            return;
        }
        if (args.length > 1 || (args.length == 1 && args[0].startsWith("-"))) {
            printUsage();
            return;
        }
        Path target = Paths.get(args.length == 1 ? args[0] : CLASS_NAME + ".java");
        if (!Files.exists(target)) {
            if (args.length == 1) System.err.println("Not found: " + target);
            printUsage();
            System.exit(1);
        }
        if (ToolProvider.getSystemJavaCompiler() == null) {
            System.err.println("No Java compiler found. Run the grader with a JDK (version 11 or newer), not a JRE.");
            System.exit(1);
        }
        checkTestJvm();
        if (Files.isDirectory(target)) {
            gradeFolder(target);
        } else {
            for (String line : grade(target, target.toString()).report) {
                System.out.println(line);
            }
        }
    }

    static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java RecursionGrader path/to/Recursion.java   grade one file and print its report");
        System.out.println("  java RecursionGrader submissions/             grade every submission in a folder");
        System.out.println("                                                (results go to " + RESULTS_DIR + File.separator + ")");
    }

    // ======================================================================
    //  Grading one submission
    // ======================================================================

    /** Grades one file. Never throws: every problem ends up in the report. */
    static Result grade(Path file, String id) {
        Result r = new Result(id);
        r.report.add("Assignment: Recursion - autograder report");
        r.report.add("Submission: " + id);
        r.report.add("");
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("recursion-grader-");
            Path classDir = Files.createDirectory(workDir.resolve("classes"));
            Compiled compiled = compile(readSource(file), classDir);
            Path classFile = classDir.resolve(compiled.className.replace('.', File.separatorChar) + ".class");
            if (!compiled.errors.isEmpty()) {
                r.report.add("The file does not compile, so every test case scores 0:");
                for (String error : compiled.errors) r.report.add("    " + error);
                if (!compiled.classNames.isEmpty() && !compiled.classNames.contains(CLASS_NAME)) {
                    r.report.add("    (The class must be named " + CLASS_NAME + "; this file declares "
                            + String.join(", ", compiled.classNames) + ".)");
                }
                r.notes.add("does not compile");
            } else if (!Files.isRegularFile(classFile)) {
                r.report.add("No class named " + CLASS_NAME + " was found"
                        + (compiled.classNames.isEmpty() ? "" : " (found: " + String.join(", ", compiled.classNames) + ")")
                        + ", so every test case scores 0.");
                r.notes.add("no class named " + CLASS_NAME);
            } else {
                testAndReport(compiled, classDir, workDir, r);
            }
        } catch (Throwable e) {
            r.report.add("The grader could not finish this submission: " + e);
            r.notes.add("grader error: " + e);
        } finally {
            deleteQuietly(workDir);
        }
        r.report.add("");
        r.report.add("Total: " + r.total() + " / " + TESTS.length);
        return r;
    }

    /** Applies Rule 2, runs the test cases in a separate JVM and writes the report. */
    static void testAndReport(Compiled compiled, Path classDir, Path workDir, Result r) throws Exception {
        Map<String, String> broken = compiled.ruleTwo;
        List<Integer> toRun = new ArrayList<>();
        for (int i = 0; i < TESTS.length; i++) {
            if (!broken.containsKey(TESTS[i].method.name)) toRun.add(i);
        }
        RunResult run = runTests(workDir, classDir, compiled.className, toRun);

        for (String note : run.notes) {
            r.report.add("Note: " + note);
            r.notes.add(note);
        }
        if (!ENFORCE_RECURSION) {
            r.report.add("Rule 2 (recursion, no loops): not checked");
        } else if (broken.isEmpty()) {
            r.report.add("Rule 2 (recursion, no loops): OK");
        } else {
            r.report.add("Rule 2 (recursion, no loops): broken");
            for (Map.Entry<String, String> b : broken.entrySet()) {
                r.report.add("    " + b.getKey() + " " + b.getValue() + ", so " + testsOf(b.getKey()) + " score 0");
            }
            r.notes.add("Rule 2 broken: " + String.join(", ", broken.keySet()));
        }

        r.report.add("");
        r.report.add(String.format("Test  %-12s  %-38s  %s", "Method", "What it checks", "Result"));
        Set<String> wrongMethods = new LinkedHashSet<>();
        List<Integer> timedOut = new ArrayList<>();
        List<Integer> stopped = new ArrayList<>();
        for (int i = 0; i < TESTS.length; i++) {
            TestCase t = TESTS[i];
            List<String> problems = broken.containsKey(t.method.name)
                    ? List.of("Rule 2: " + t.method.name + " " + broken.get(t.method.name))
                    : run.problems.getOrDefault(i, List.of());
            boolean pass = run.passed.contains(i) && problems.isEmpty();
            r.marks[i] = pass ? 1 : 0;
            r.report.add(String.format("%4d  %-12s  %-38s  %s", i + 1, t.method.name, t.description, pass ? "PASS  1" : "FAIL  0"));
            for (String problem : problems) {
                r.report.add("          " + problem);
                if (problem.startsWith("method not found") || problem.startsWith(t.method.name + " is not static")) {
                    wrongMethods.add(t.method.name);
                }
                if (problem.contains(TIMED_OUT) && !timedOut.contains(i + 1)) timedOut.add(i + 1);
                if (problem.contains(STOPPED) && !stopped.contains(i + 1)) stopped.add(i + 1);
            }
        }
        if (!wrongMethods.isEmpty()) r.notes.add("wrong or missing method: " + String.join(", ", wrongMethods));
        if (!timedOut.isEmpty()) r.notes.add("out of time: " + testNumbers(timedOut));
        if (!stopped.isEmpty()) r.notes.add("stopped the test JVM (System.exit?): " + testNumbers(stopped));
    }

    /** "test 5", "tests 3, 4", "tests 1-10": a short list of test numbers for grades.csv. */
    static String testNumbers(List<Integer> numbers) {
        List<String> parts = new ArrayList<>();
        int i = 0;
        while (i < numbers.size()) {
            int j = i;
            while (j + 1 < numbers.size() && numbers.get(j + 1) == numbers.get(j) + 1) j++;
            if (j - i >= 2) {
                parts.add(numbers.get(i) + "-" + numbers.get(j));
            } else {
                for (int k = i; k <= j; k++) parts.add(String.valueOf(numbers.get(k)));
            }
            i = j + 1;
        }
        return (numbers.size() == 1 ? "test " : "tests ") + String.join(", ", parts);
    }

    /** "tests 5 and 6": the numbers of the test cases for one method. */
    static String testsOf(String method) {
        List<String> numbers = new ArrayList<>();
        for (int i = 0; i < TESTS.length; i++) {
            if (TESTS[i].method.name.equals(method)) numbers.add(String.valueOf(i + 1));
        }
        if (numbers.size() == 1) return "test " + numbers.get(0);
        return "tests " + String.join(", ", numbers.subList(0, numbers.size() - 1)) + " and " + numbers.get(numbers.size() - 1);
    }

    // ======================================================================
    //  Compiling a submission (in memory, whatever the file is called)
    // ======================================================================

    static Compiled compile(String source, Path classDir) throws IOException {
        Compiled result = new Compiled();
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        // Compiled as Recursion.java, so a renamed file (as Canvas does) still compiles.
        JavaFileObject unit = new SimpleJavaFileObject(URI.create("string:///" + CLASS_NAME + ".java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return source;
            }
        };
        try (StandardJavaFileManager files = javac.getStandardFileManager(diagnostics, Locale.ENGLISH, StandardCharsets.UTF_8)) {
            files.setLocation(StandardLocation.CLASS_OUTPUT, List.of(classDir.toFile()));
            files.setLocation(StandardLocation.CLASS_PATH, List.of(classDir.toFile()));   // see nothing else on the disk
            JavacTask task = (JavacTask) javac.getTask(null, files, diagnostics,
                    List.of("-g", "-proc:none", "-nowarn", "-Xlint:none"), null, List.of(unit));
            try {
                List<CompilationUnitTree> units = new ArrayList<>();
                for (CompilationUnitTree u : task.parse()) units.add(u);
                // Read the syntax trees now: javac empties them while it generates the class files.
                String packagePrefix = "";
                for (CompilationUnitTree u : units) {
                    if (u.getPackageName() != null) packagePrefix = u.getPackageName() + ".";   // a package line is allowed
                    for (Object type : u.getTypeDecls()) {
                        if (type instanceof ClassTree) result.classNames.add(((ClassTree) type).getSimpleName().toString());
                    }
                }
                result.className = packagePrefix + CLASS_NAME;
                result.ruleTwo = ENFORCE_RECURSION ? ruleTwoViolations(units) : Collections.emptyMap();
                task.generate();
            } catch (RuntimeException | Error e) {
                result.errors.add("the compiler failed: " + oneLine(e.toString()));
            }
        }
        int errorCount = 0;
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) continue;
            errorCount++;
            if (errorCount <= 5) {
                String where = d.getLineNumber() > 0 ? "line " + d.getLineNumber() + ": " : "";
                result.errors.add(where + oneLine(d.getMessage(Locale.ENGLISH)));
            }
        }
        if (errorCount > 5) result.errors.add("... and " + (errorCount - 5) + " more errors");
        return result;
    }

    // ======================================================================
    //  Rule 2: each method calls itself and uses no loops (read from the source)
    // ======================================================================

    /** Returns {method name -> what is wrong} for each of the five methods that breaks Rule 2. */
    static Map<String, String> ruleTwoViolations(List<CompilationUnitTree> units) {
        Set<String> classNames = new HashSet<>();
        Map<String, Set<String>> calls = new HashMap<>();       // method -> names of the methods it calls
        Map<String, Set<Integer>> paramCounts = new HashMap<>(); // method -> its numbers of parameters
        Map<String, String> loops = new HashMap<>();            // method -> the first kind of loop in it

        TreeScanner<Void, Void> classFinder = new TreeScanner<Void, Void>() {
            @Override
            public Void visitClass(ClassTree node, Void unused) {
                classNames.add(node.getSimpleName().toString());
                return super.visitClass(node, unused);
            }
        };
        // The String argument is the name of the method being scanned (null outside methods).
        TreeScanner<Void, String> scanner = new TreeScanner<Void, String>() {
            @Override
            public Void visitMethod(MethodTree node, String inMethod) {
                String name = node.getName().toString();
                calls.computeIfAbsent(name, k -> new LinkedHashSet<>());
                paramCounts.computeIfAbsent(name, k -> new HashSet<>()).add(node.getParameters().size());
                return super.visitMethod(node, name);
            }

            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, String inMethod) {
                String callee = calledMethod(node.getMethodSelect(), classNames);
                if (inMethod != null && callee != null) calls.get(inMethod).add(callee);
                return super.visitMethodInvocation(node, inMethod);
            }

            @Override
            public Void visitForLoop(ForLoopTree node, String inMethod) {
                loop(inMethod, "for");
                return super.visitForLoop(node, inMethod);
            }

            @Override
            public Void visitEnhancedForLoop(EnhancedForLoopTree node, String inMethod) {
                loop(inMethod, "for");
                return super.visitEnhancedForLoop(node, inMethod);
            }

            @Override
            public Void visitWhileLoop(WhileLoopTree node, String inMethod) {
                loop(inMethod, "while");
                return super.visitWhileLoop(node, inMethod);
            }

            @Override
            public Void visitDoWhileLoop(DoWhileLoopTree node, String inMethod) {
                loop(inMethod, "do-while");
                return super.visitDoWhileLoop(node, inMethod);
            }

            private void loop(String inMethod, String kind) {
                if (inMethod != null) loops.putIfAbsent(inMethod, kind);
            }
        };
        for (CompilationUnitTree u : units) classFinder.scan(u, null);
        for (CompilationUnitTree u : units) scanner.scan(u, null);

        Map<String, String> violations = new LinkedHashMap<>();
        for (Spec spec : METHODS) {
            // A missing method (or one with the wrong parameters) fails its tests anyway.
            if (!paramCounts.getOrDefault(spec.name, Set.of()).contains(spec.params.length)) continue;
            List<String> reachable = reachableFrom(spec.name, calls);   // the method itself comes first
            String withLoop = reachable.stream().filter(loops::containsKey).findFirst().orElse(null);
            if (withLoop != null) {
                violations.put(spec.name, "uses a " + loops.get(withLoop) + " loop"
                        + (withLoop.equals(spec.name) ? "" : " (in " + withLoop + ")"));
            } else if (reachable.stream().noneMatch(m -> isRecursive(m, calls))) {
                violations.put(spec.name, "never calls itself");
            }
        }
        return violations;
    }

    /** The name of the method called, if it is one of ours: foo(...), Recursion.foo(...) or this.foo(...). */
    static String calledMethod(ExpressionTree select, Set<String> classNames) {
        if (select instanceof IdentifierTree) {
            return ((IdentifierTree) select).getName().toString();
        }
        if (select instanceof MemberSelectTree) {
            MemberSelectTree member = (MemberSelectTree) select;
            ExpressionTree target = member.getExpression();
            String targetName = target instanceof IdentifierTree ? ((IdentifierTree) target).getName().toString()
                    : target instanceof MemberSelectTree ? ((MemberSelectTree) target).getIdentifier().toString()
                    : null;
            if (targetName != null && (targetName.equals("this") || classNames.contains(targetName))) {
                return member.getIdentifier().toString();
            }
        }
        return null;
    }

    /** Every method reachable from start through calls, start included (in breadth-first order). */
    static List<String> reachableFrom(String start, Map<String, Set<String>> calls) {
        List<String> order = new ArrayList<>();
        Set<String> seen = new HashSet<>(List.of(start));
        Deque<String> todo = new ArrayDeque<>(List.of(start));
        while (!todo.isEmpty()) {
            String m = todo.removeFirst();
            order.add(m);
            for (String next : calls.get(m)) {
                if (calls.containsKey(next) && seen.add(next)) todo.addLast(next);
            }
        }
        return order;
    }

    /** True if m can call itself again, directly or through other methods. */
    static boolean isRecursive(String m, Map<String, Set<String>> calls) {
        for (String next : calls.get(m)) {
            if (calls.containsKey(next) && reachableFrom(next, calls).contains(m)) return true;
        }
        return false;
    }

    // ======================================================================
    //  Running the tests in a separate JVM
    // ======================================================================

    static final String TEST_JVM_FLAG = "--run-tests";   // internal: starts the test JVM
    static final String TAG = "@@grader@@ ";             // marks the test JVM's messages to the grader
    static final String TIMED_OUT = "did not finish within";
    static final String STOPPED = "the test JVM stopped";

    /** Makes sure a test JVM can start, so that a set-up problem shows up once rather than once per student. */
    static void checkTestJvm() {
        Path workDir = null;
        try {
            workDir = Files.createTempDirectory("recursion-grader-");
            JvmRun run = startTestJvm(workDir, List.of("--ping"), 60_000);
            if (run.lines.contains("READY")) return;
            System.err.println("Could not start a separate JVM to run the tests." + (run.errors.isEmpty() ? "" : " It said: " + run.errors));
        } catch (Exception e) {
            System.err.println("Could not start a separate JVM to run the tests: " + (e.getMessage() != null ? e.getMessage() : e));
        } finally {
            deleteQuietly(workDir);
        }
        System.err.println("Compile the grader with  javac RecursionGrader.java  and run it with  java RecursionGrader ...");
        System.exit(1);
    }

    /**
     * Runs the given test cases (by index) in a test JVM. If the test JVM dies or hangs part-way
     * (System.exit, an infinite loop), the test case it was running scores 0 and a new test JVM
     * carries on with the remaining test cases.
     */
    static RunResult runTests(Path workDir, Path classDir, String className, List<Integer> tests) throws Exception {
        RunResult result = new RunResult();
        List<Integer> todo = new ArrayList<>(tests);
        boolean firstRun = true;
        while (!todo.isEmpty()) {
            String testList = todo.stream().map(String::valueOf).collect(Collectors.joining(","));
            long timeLimit = 20_000 + todo.size() * (TIME_LIMIT_MS + 1_000);
            JvmRun run = startTestJvm(workDir, List.of(classDir.toString(), className, testList), timeLimit);

            boolean ready = false;
            Set<Integer> done = new HashSet<>();
            String lastCall = null;   // the call that was running most recently
            for (String line : run.lines) {
                String kind = firstWord(line);
                String rest = afterFirstWord(line);
                try {
                    if (kind.equals("READY")) ready = true;
                    else if (kind.equals("NOTE") && firstRun) result.notes.add(rest);
                    else if (kind.equals("ERROR")) result.startError = rest;
                    else if (kind.equals("RUNNING")) lastCall = afterFirstWord(rest);
                    else if (kind.equals("PROBLEM")) result.problem(Integer.parseInt(firstWord(rest)), afterFirstWord(rest));
                    else if (kind.equals("FAIL")) done.add(Integer.parseInt(rest));
                    else if (kind.equals("PASS")) {
                        done.add(Integer.parseInt(rest));
                        result.passed.add(Integer.parseInt(rest));
                    }
                } catch (NumberFormatException e) {
                    // not one of our lines; ignore it
                }
            }
            if (!ready) {
                String why = result.startError != null ? result.startError
                        : run.errors.isEmpty() ? "the test JVM did not start" : run.errors;
                for (int i : todo) result.problem(i, "could not run the tests: " + shorten(why, 300));
                break;
            }
            List<Integer> left = new ArrayList<>();
            for (int i : todo) {
                if (!done.contains(i)) left.add(i);
            }
            if (left.isEmpty()) break;
            int stopped = left.remove(0);   // the test case that was running when the test JVM stopped
            String call = lastCall == null ? "" : lastCall + ": ";
            result.problem(stopped, run.finished
                    ? call + STOPPED + " during this call (does the code call System.exit?)"
                    : call + TIMED_OUT + " the time limit (an infinite loop?)");
            todo = left;
            firstRun = false;
        }
        return result;
    }

    /** Starts a test JVM with the given arguments and waits (at most timeLimitMs) for it to finish. */
    static JvmRun startTestJvm(Path workDir, List<String> args, long timeLimitMs) throws Exception {
        List<String> command = testJvmCommand();
        command.addAll(args);
        Path out = workDir.resolve("test-jvm-output.txt");
        Path err = workDir.resolve("test-jvm-errors.txt");
        Process process = new ProcessBuilder(command).redirectOutput(out.toFile()).redirectError(err.toFile()).start();
        JvmRun run = new JvmRun();
        run.finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
        if (!run.finished) {
            process.destroyForcibly();
            process.waitFor();
        }
        for (String line : readLines(out)) {
            if (line.startsWith(TAG)) run.lines.add(line.substring(TAG.length()));
        }
        run.errors = readLines(err).stream()
                .filter(line -> !line.startsWith("Picked up "))   // JAVA_TOOL_OPTIONS notices
                .collect(Collectors.joining(" ")).trim();
        return run;
    }

    /** The command that starts a new JVM running this grader in test mode. */
    static List<String> testJvmCommand() throws Exception {
        String java = Paths.get(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java").toString();
        List<String> command = new ArrayList<>(List.of(java, "-Xmx256m"));
        CodeSource code = RecursionGrader.class.getProtectionDomain().getCodeSource();
        if (code == null || code.getLocation() == null) {   // e.g. "java RecursionGrader.java" on JDK 11
            throw new IllegalStateException("cannot tell where the grader's class files are");
        }
        Path self = Paths.get(code.getLocation().toURI());
        if (self.toString().endsWith(".java")) {
            command.add(self.toString());                        // the grader was started as: java RecursionGrader.java
        } else {
            command.add("-cp");
            command.add(self.toString());                        // the folder (or jar) holding RecursionGrader.class
            command.add(RecursionGrader.class.getName());
        }
        command.add(TEST_JVM_FLAG);
        return command;
    }

    /** The test JVM: loads the student's class, runs the test cases and reports each result to the grader. */
    static void testJvmMain(String[] args) throws Exception {
        PrintStream toGrader = new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8");
        if (args.length == 2 && args[1].equals("--ping")) {
            toGrader.println(TAG + "READY");
            Runtime.getRuntime().halt(0);
        }
        Path classDir = Paths.get(args[1]);
        String className = args[2];
        List<Integer> tests = new ArrayList<>();
        for (String s : args[3].split(",")) tests.add(Integer.parseInt(s));

        // Hide anything the student's code prints, and give it an empty System.in.
        PrintStream nowhere = new PrintStream(OutputStream.nullOutputStream());
        System.setOut(nowhere);
        System.setErr(nowhere);
        System.setIn(new ByteArrayInputStream(new byte[0]));

        Class<?> cls;
        try {
            // The parent is the platform class loader, so no other Recursion.class on the disk can get in the way.
            URLClassLoader loader = new URLClassLoader(new URL[]{classDir.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
            cls = Class.forName(className, false, loader);
        } catch (Throwable e) {
            toGrader.println(TAG + "ERROR could not load class " + className + ": " + oneLine(e.toString()));
            Runtime.getRuntime().halt(1);
            return;
        }
        toGrader.println(TAG + "READY");

        // Find the five methods. A missing method fails only its own test cases.
        Map<String, Method> found = new HashMap<>();
        Map<String, String> missing = new HashMap<>();
        for (Spec spec : METHODS) {
            try {
                Method m = cls.getDeclaredMethod(spec.name, spec.params);
                if (!Modifier.isStatic(m.getModifiers())) {
                    missing.put(spec.name, spec.name + " is not static; it should be: " + spec.declaration);
                    continue;
                }
                if (m.getReturnType() != spec.returnType) {
                    toGrader.println(TAG + "NOTE " + spec.name + " returns " + m.getReturnType().getSimpleName()
                            + ", but the handout says " + spec.returnType.getSimpleName());
                }
                m.setAccessible(true);
                found.put(spec.name, m);
            } catch (NoSuchMethodException | LinkageError e) {
                missing.put(spec.name, "method not found; it should be: " + spec.declaration + similarMethods(cls, spec.name));
            }
        }

        for (int i : tests) {
            TestCase t = TESTS[i];
            String runningTag = TAG + "RUNNING " + i + " ";
            List<String> problems = found.containsKey(t.method.name)
                    ? runTestCase(found.get(t.method.name), t, label -> toGrader.println(runningTag + oneLine(label)))
                    : List.of(missing.get(t.method.name));
            for (String problem : problems) toGrader.println(TAG + "PROBLEM " + i + " " + oneLine(problem));
            toGrader.println(TAG + (problems.isEmpty() ? "PASS " : "FAIL ") + i);
        }
        toGrader.flush();
        Runtime.getRuntime().halt(0);   // stop now, even if a test case is still stuck in an infinite loop
    }

    /**
     * Runs every call in one test case and returns what went wrong (an empty list means PASS).
     * The calls run in their own thread, so that an infinite loop only costs this test case.
     * Anything the student's code throws is caught and described; the next call then runs.
     * onCall hears about each call just before it starts.
     */
    static List<String> runTestCase(Method method, TestCase t, Consumer<String> onCall) throws InterruptedException {
        String className = method.getDeclaringClass().getName();
        List<String> problems = Collections.synchronizedList(new ArrayList<>());
        AtomicReference<String> running = new AtomicReference<>(null);
        AtomicInteger checked = new AtomicInteger();   // calls whose result has been checked
        Thread worker = new Thread(() -> {
            try {
                for (Call c : t.calls) {
                    String label = t.method.name + "(" + formatArgs(c.args) + ")";
                    running.set(label);
                    onCall.accept(label);
                    try {
                        try {
                            Object actual = method.invoke(null, freshCopy(c.args));
                            if (!sameValue(c.expected, actual)) {
                                problems.add(label + ": expected " + format(c.expected) + ", got " + format(actual));
                            }
                        } catch (InvocationTargetException e) {   // the student's code threw an exception
                            problems.add(label + ": " + describe(e.getCause() != null ? e.getCause() : e, className));
                        }
                    } catch (Throwable e) {   // anything else, e.g. an exception whose getMessage() itself throws
                        problems.add(label + ": threw an exception that the grader could not describe ("
                                + e.getClass().getSimpleName() + ")");
                    }
                    checked.incrementAndGet();
                }
            } catch (Throwable e) {
                problems.add("could not finish this test case (" + e.getClass().getSimpleName() + ")");
            }
            running.set(null);
        }, "test-" + t.method.name);
        worker.setDaemon(true);
        worker.start();
        worker.join(TIME_LIMIT_MS);
        if (worker.isAlive()) {   // still running: give up on it (the test JVM is halted at the end)
            String label = running.get();
            problems.add((label == null ? "" : label + ": ") + TIMED_OUT + " " + seconds(TIME_LIMIT_MS) + " (an infinite loop?)");
        } else if (checked.get() < t.calls.length && problems.isEmpty()) {
            problems.add("could not finish this test case");   // never report PASS unless every call was checked
        }
        return new ArrayList<>(problems);
    }

    /** One line about an exception from the student's code: its type, where it came from, and its message. */
    static String describe(Throwable e, String className) {
        if (e instanceof ExceptionInInitializerError && e.getCause() != null) e = e.getCause();
        StringBuilder s = new StringBuilder("threw ").append(e.getClass().getSimpleName());
        for (StackTraceElement frame : e.getStackTrace()) {
            String c = frame.getClassName();
            if ((c.equals(className) || c.startsWith(className + "$")) && frame.getLineNumber() > 0) {
                s.append(" at line ").append(frame.getLineNumber()).append(" (in ").append(frame.getMethodName()).append(")");
                break;
            }
        }
        if (e instanceof StackOverflowError) {
            s.append(": infinite recursion? Check that every call gets closer to a base case");
        } else if (e.getMessage() != null) {
            s.append(": ").append(shorten(oneLine(e.getMessage()), 200));
        }
        return s.toString();
    }

    static String similarMethods(Class<?> cls, String name) {
        List<String> similar = new ArrayList<>();
        try {
            for (Method m : cls.getDeclaredMethods()) {
                if (m.getName().equalsIgnoreCase(name)) {
                    similar.add((Modifier.isStatic(m.getModifiers()) ? "static " : "") + m.getReturnType().getSimpleName()
                            + " " + m.getName() + "(" + Arrays.stream(m.getParameterTypes())
                            .map(Class::getSimpleName).collect(Collectors.joining(", ")) + ")");
                }
            }
        } catch (LinkageError e) {
            // cannot list the methods; say nothing more
        }
        return similar.isEmpty() ? "" : " (found: " + String.join(", ", similar) + ")";
    }

    /** Each call gets its own copy of any array, so a method that changes its array cannot affect later calls. */
    static Object[] freshCopy(Object[] args) {
        Object[] copy = args.clone();
        for (int i = 0; i < copy.length; i++) {
            if (copy[i] instanceof int[]) copy[i] = ((int[]) copy[i]).clone();
        }
        return copy;
    }

    /** Compares numbers by value, so an int result still matches a long expected value (and the other way round). */
    static boolean sameValue(Object expected, Object actual) {
        if (expected instanceof Number && actual instanceof Number) {
            if (isWholeNumber(expected) && isWholeNumber(actual)) {
                return ((Number) expected).longValue() == ((Number) actual).longValue();
            }
            return ((Number) expected).doubleValue() == ((Number) actual).doubleValue();
        }
        return Objects.equals(expected, actual);
    }

    static boolean isWholeNumber(Object x) {
        return x instanceof Long || x instanceof Integer || x instanceof Short || x instanceof Byte;
    }

    // ======================================================================
    //  Folder mode
    // ======================================================================

    static final Pattern DECLARES_CLASS = Pattern.compile("\\bclass\\s+" + CLASS_NAME + "\\b");

    static void gradeFolder(Path folder) throws IOException {
        List<Path> submissions = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        List<Path> all;
        try (Stream<Path> paths = Files.walk(folder)) {
            all = paths.filter(Files::isRegularFile).sorted(Comparator.comparing(Path::toString)).collect(Collectors.toList());
        }
        for (Path p : all) {
            Path relative = folder.relativize(p);
            String name = p.getFileName().toString();
            if (!name.endsWith(".java") || isJunk(relative) || name.equals(RecursionGrader.class.getSimpleName() + ".java")) continue;
            if (name.toLowerCase(Locale.ROOT).contains(CLASS_NAME.toLowerCase(Locale.ROOT))
                    || DECLARES_CLASS.matcher(readSource(p)).find()) {
                submissions.add(p);
            } else {
                skipped.add(slashes(relative));
            }
        }
        if (submissions.isEmpty()) {
            System.out.println("No submissions found in " + folder + " (looking for .java files named like " + CLASS_NAME + ".java).");
            return;
        }

        Path feedbackDir = RESULTS_DIR.resolve("feedback");
        Files.createDirectories(feedbackDir);
        Path csvFile = RESULTS_DIR.resolve("grades.csv");
        System.out.println("Grading " + submissions.size() + " submission(s) in " + folder + " ...");
        int sum = 0;
        try (BufferedWriter csv = Files.newBufferedWriter(csvFile, StandardCharsets.UTF_8)) {
            List<String> header = new ArrayList<>(List.of("submission", "file"));
            for (int i = 1; i <= TESTS.length; i++) header.add("T" + i);
            header.addAll(List.of("total", "notes"));
            csv.write(String.join(",", header));
            csv.newLine();

            for (Path file : submissions) {
                String id = submissionId(folder, file);
                Result r = grade(file, id);
                sum += r.total();
                Files.write(feedbackDir.resolve(safeFileName(id) + ".txt"), r.report, StandardCharsets.UTF_8);

                List<String> row = new ArrayList<>(List.of(id, slashes(folder.relativize(file))));
                for (int mark : r.marks) row.add(String.valueOf(mark));
                row.add(String.valueOf(r.total()));
                row.add(String.join("; ", r.notes));
                csv.write(row.stream().map(RecursionGrader::csvField).collect(Collectors.joining(",")));
                csv.newLine();
                csv.flush();

                System.out.println(String.format("  %-44s %2d / %d%s", id, r.total(), TESTS.length,
                        r.notes.isEmpty() ? "" : "   " + String.join("; ", r.notes)));
            }
        }
        System.out.println();
        System.out.println(String.format(Locale.ROOT, "Done. Average: %.1f / %d", (double) sum / submissions.size(), TESTS.length));
        System.out.println("Grades:   " + csvFile);
        System.out.println("Feedback: " + feedbackDir + File.separator);
        if (!skipped.isEmpty()) {
            System.out.println("Skipped " + skipped.size() + " other .java file(s): " + String.join(", ", skipped));
        }
    }

    /** macOS zip leftovers and the grader's own output folder. */
    static boolean isJunk(Path relative) {
        for (Path part : relative) {
            String s = part.toString();
            if (s.equals("__MACOSX") || s.startsWith("._") || s.equals(RESULTS_DIR.toString())) return true;
        }
        return false;
    }

    /** "jsmith" for jsmith/Recursion.java; otherwise the path without ".java". */
    static String submissionId(Path folder, Path file) {
        Path relative = folder.relativize(file);
        if (relative.getFileName().toString().equals(CLASS_NAME + ".java") && relative.getParent() != null) {
            return slashes(relative.getParent());
        }
        String s = slashes(relative);
        return s.substring(0, s.length() - ".java".length());
    }

    static String safeFileName(String id) {
        return id.replace("/", "__").replaceAll("[^A-Za-z0-9._-]", "_");
    }

    static String csvField(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    // ======================================================================
    //  Small helpers
    // ======================================================================

    static String readSource(Path file) throws IOException {
        String s = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        return s.length() > 0 && s.charAt(0) == 0xFEFF ? s.substring(1) : s;   // drop the byte-order mark some Windows editors add
    }

    static List<String> readLines(Path file) {
        try {
            return Arrays.asList(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).split("\\R"));
        } catch (IOException e) {
            return List.of();
        }
    }

    static void deleteQuietly(Path dir) {
        if (dir == null) return;
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).collect(Collectors.toList())) {
                Files.deleteIfExists(p);
            }
        } catch (IOException | RuntimeException e) {
            // a leftover temporary folder does no harm
        }
    }

    /** A value written the way it would appear in Java code. */
    static String format(Object value) {
        if (value instanceof String) return "\"" + shorten(escape((String) value), 80) + "\"";
        if (value instanceof Character) return "'" + escape(value.toString()) + "'";
        if (value instanceof int[]) {
            return "new int[]{" + Arrays.stream((int[]) value).mapToObj(String::valueOf).collect(Collectors.joining(", ")) + "}";
        }
        return String.valueOf(value);
    }

    static String formatArgs(Object[] args) {
        return Arrays.stream(args).map(RecursionGrader::format).collect(Collectors.joining(", "));
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"':  b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (ch < 32) b.append(String.format("\\u%04x", (int) ch));
                    else b.append(ch);
            }
        }
        return b.toString();
    }

    static String oneLine(String s) {
        return s.replaceAll("\\s*\\R\\s*", "; ").trim();
    }

    static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "... (" + s.length() + " characters)";
    }

    static String seconds(long ms) {
        return (ms % 1000 == 0 ? String.valueOf(ms / 1000) : String.valueOf(ms / 1000.0)) + " seconds";
    }

    static String slashes(Path p) {
        return p.toString().replace('\\', '/');
    }

    static String firstWord(String s) {
        int space = s.indexOf(' ');
        return space < 0 ? s : s.substring(0, space);
    }

    static String afterFirstWord(String s) {
        int space = s.indexOf(' ');
        return space < 0 ? "" : s.substring(space + 1);
    }

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    // ======================================================================
    //  Building blocks
    // ======================================================================

    /** One of the methods that students write. */
    static final class Spec {
        final String declaration;    // as written in the handout
        final Class<?> returnType;
        final String name;
        final Class<?>[] params;

        Spec(String declaration, Class<?> returnType, String name, Class<?>... params) {
            this.declaration = declaration;
            this.returnType = returnType;
            this.name = name;
            this.params = params;
        }
    }

    /** One call in a test case: the arguments and the value it must return. */
    static final class Call {
        final Object[] args;
        Object expected;

        Call(Object[] args) {
            this.args = args;
        }

        Call returns(Object value) {
            expected = value;
            return this;
        }
    }

    /** One test case: 1 mark, earned only if every call returns the expected value. */
    static final class TestCase {
        final Spec method;
        final String description;
        final Call[] calls;

        TestCase(Spec method, String description, Call[] calls) {
            this.method = method;
            this.description = description;
            this.calls = calls;
        }
    }

    static Call call(Object... args) {
        return new Call(args);
    }

    static TestCase test(String method, String description, Call... calls) {
        for (Spec spec : METHODS) {
            if (spec.name.equals(method)) return new TestCase(spec, description, calls);
        }
        throw new IllegalArgumentException("No such method in METHODS: " + method);
    }

    /** The marks and the report for one submission. */
    static final class Result {
        final String id;
        final int[] marks = new int[TESTS.length];
        final List<String> report = new ArrayList<>();
        final Set<String> notes = new LinkedHashSet<>();   // short notes for grades.csv

        Result(String id) {
            this.id = id;
        }

        int total() {
            int sum = 0;
            for (int m : marks) sum += m;
            return sum;
        }
    }

    static final class Compiled {
        final List<String> errors = new ArrayList<>();
        final List<String> classNames = new ArrayList<>();   // the top-level classes in the file
        String className = CLASS_NAME;                       // with the package, if there is one
        Map<String, String> ruleTwo = Collections.emptyMap(); // method -> how it breaks Rule 2
    }

    /** What the test JVM printed for the grader. */
    static final class JvmRun {
        final List<String> lines = new ArrayList<>();
        boolean finished;    // false if it was stopped for taking too long
        String errors = "";  // what it printed on stderr
    }

    /** The results of all the test cases for one submission. */
    static final class RunResult {
        final Map<Integer, List<String>> problems = new HashMap<>();
        final Set<Integer> passed = new HashSet<>();
        final List<String> notes = new ArrayList<>();
        String startError;

        void problem(int test, String text) {
            problems.computeIfAbsent(test, k -> new ArrayList<>()).add(text);
        }
    }
}

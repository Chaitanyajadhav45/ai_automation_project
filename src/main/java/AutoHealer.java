import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AutoHealer {

    // ---- Settings: change these to point at your own project later ----
    static final Path WORKING_DIR = Path.of("practice");
    static final String FILE_TO_FIX = "Calc.java";   // relative to WORKING_DIR
    static final List<String> TEST_COMMAND = List.of("java", "Calc.java");
    static final int MAX_RUNS = 4;                   // test runs, so at most 3 fixes
    // --------------------------------------------------------------------

    record RunResult(int exitCode, String output) {}

    public static void main(String[] args) throws Exception {
        Path file = WORKING_DIR.resolve(FILE_TO_FIX);
        Path backup = WORKING_DIR.resolve(FILE_TO_FIX + ".original");
        Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);

        for (int run = 1; run <= MAX_RUNS; run++) {
            System.out.println("=== Run " + run + " ===");
            RunResult result = runTest();

            if (result.exitCode() == 0) {
                System.out.println("PASSED. The test now succeeds.");
                return;
            }
            System.out.println("FAILED (exit code " + result.exitCode() + ").");

            if (run == MAX_RUNS) {
                break;
            }

            System.out.println("Asking the model for a fix...");
            String error = shorten(result.output(), 8000);
            String code = Files.readString(file);

            String reply = FirstCall.askGemini(buildPrompt(error, code));
            String fixed = extractCodeBlock(reply);

            if (fixed == null) {
                System.out.println("The reply had no code block. Stopping. Reply was:\n" + reply);
                return;
            }

            Files.writeString(file, fixed);
            System.out.println("Applied a fix to " + file + " (original saved as " + backup + ")");
            Thread.sleep(5000); // stay within the free-tier rate limit
        }

        System.out.println("Still failing after " + MAX_RUNS + " runs. Stopping.");
    }

    static RunResult runTest() throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(TEST_COMMAND);
        pb.directory(WORKING_DIR.toFile());
        pb.redirectErrorStream(true); // merge error output into normal output
        Process process = pb.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();
        return new RunResult(exitCode, output);
    }

    static String buildPrompt(String error, String code) {
        return """
                You are an expert Java and Selenium test automation engineer.
                A test failed. This is the console output:

                %s

                This is the complete file that needs fixing:

                %s

                Fix the problem with the smallest change possible.
                Reply with the COMPLETE corrected file in a single java code block
                and nothing else.
                """.formatted(error, code);
    }

    static String extractCodeBlock(String reply) {
        String fence = "`".repeat(3);
        Pattern p = Pattern.compile(fence + "(?:java)?[ \\t]*\\R(.*?)" + fence, Pattern.DOTALL);
        Matcher m = p.matcher(reply);
        return m.find() ? m.group(1) : null;
    }

    static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max) + "\n...(output cut)";
    }
}
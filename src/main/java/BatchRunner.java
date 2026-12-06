import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class BatchRunner {

    public static void main(String[] args) throws Exception {
        List<Path> cases;
        try (Stream<Path> dirs = Files.list(Path.of("cases"))) {
            cases = dirs.filter(Files::isDirectory).sorted().toList();
        }

        for (Path dir : cases) {
            System.out.println("=== " + dir.getFileName() + " ===");
            try {
                String error = Files.readString(dir.resolve("error.txt"));
                String code = Files.readString(dir.resolve("code.txt"));

                String answer = FirstCall.askGemini(CodeHealer.buildPrompt(error, code));
                System.out.println("Asking the model...");

                Files.writeString(dir.resolve("answer.txt"), answer);
                System.out.println(answer);
            } catch (Exception e) {
                System.out.println("FAILED: " + e.getMessage());
            }
            System.out.println();
            Thread.sleep(5000); // pause to stay within the free-tier rate limit
        }
    }
}
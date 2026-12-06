import java.nio.file.Files;
import java.nio.file.Path;

public class CodeHealer {

    public static void main(String[] args) throws Exception {
        String error = Files.readString(Path.of("samples/error.txt"));
        String code = Files.readString(Path.of("samples/code.txt"));
        System.out.println(FirstCall.askGemini(buildPrompt(error, code)));
    }

    static String buildPrompt(String error, String code) {
        return """
                You are an expert Java and Selenium test automation engineer.
                A test failed. Here is the console error:

                %s

                Here is the code that failed:

                %s

                Explain the cause in one or two sentences, then give the corrected code
                in a single code block.
                """.formatted(error, code);
    }
}
# ai_project

A Java prototype that helps fix failing Selenium tests with AI. It reads a test's console error and the code that failed, sends both to Google's Gemini API, and saves the suggested explanation and corrected code.

> Status: early prototype. Suggestions are for you to review, and nothing changes your code automatically.

## How it works

1. Each failure lives in its own folder under `cases/`, with an `error.txt` and a `code.txt`.
2. `BatchRunner` loops over every case folder.
3. `CodeHealer` combines the error and code into one prompt.
4. `FirstCall` sends the prompt to the Gemini API and extracts the reply.
5. The answer is printed in the terminal and saved as `answer.txt` in the case folder.

## Requirements

- Java 21 (or the version set in `pom.xml`)
- Maven
- A free Gemini API key from Google AI Studio

## Setup

1. Save your key as an environment variable named `GEMINI_API_KEY`. Never put it in the code or commit it.
   - Windows (PowerShell): `setx GEMINI_API_KEY "your-key"`, then restart your terminal or IDE
   - Mac/Linux: `export GEMINI_API_KEY="your-key"`
2. Add failures under `cases/`:

   ```
   cases/
     case1/
       error.txt   # the console error or stack trace
       code.txt    # the code that failed
   ```

## Run

```
mvn -q compile exec:java
```

## Project structure

```
pom.xml                   Maven build file and dependencies
src/main/java/
  BatchRunner.java        runs every case in cases/
  CodeHealer.java         builds the prompt
  FirstCall.java          sends requests to Gemini and reads replies
cases/                    your failing-test examples
```

## Limitations

- The model only sees the error and code you give it, not the web page or the rest of your test project, so some fixes will be guesses.
- Your error text and code are sent to Google's servers. Check Google's terms before using it with private or company code.

## Roadmap

- Apply the suggested fix to the file automatically
- Re-run the test after the fix and retry if it still fails
- Score results across a larger set of real failures
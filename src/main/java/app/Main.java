package app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        run(input, System.out);
    }

    public static void run(BufferedReader input, PrintStream output) throws IOException {
        CommandProcessor processor = new CommandProcessor();
        String line;
        while (!processor.isExitRequested() && (line = input.readLine()) != null) {
            String response = processor.execute(line);
            if (response != null) {
                output.println(response);
            }
        }
    }
}

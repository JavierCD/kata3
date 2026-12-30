package software.ulpgc.katas.adapters;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import software.ulpgc.katas.domain.model.UserSummary;
import software.ulpgc.katas.ports.SummaryWriter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class JsonFileSummaryWriter implements SummaryWriter {
    private final Path outputPath;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public JsonFileSummaryWriter(Path outputPath) {
        this.outputPath = outputPath;
    }

    @Override
    public void write(UserSummary summary) {
        try {
            if (outputPath.getParent() != null) {
                Files.createDirectories(outputPath.getParent());
            }
            Files.writeString(outputPath, gson.toJson(summary), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Error writing JSON file " + outputPath + ": " + e.getMessage(), e);
        }
    }
}
package com.aibusiness;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class LeadService {

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private final Path storageDirectory =
            Path.of("data", "leads");

    public Path saveLead(Lead lead) throws IOException {

        Files.createDirectories(storageDirectory);

        Path file = storageDirectory.resolve(
                lead.id() + ".json"
        );

        String json = objectMapper
                .writerWithDefaultPrettyPrinter()
                .writeValueAsString(lead);

        Files.writeString(
                file,
                json,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
        );

        return file.toAbsolutePath();
    }
}
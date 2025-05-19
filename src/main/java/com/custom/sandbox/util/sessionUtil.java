package com.custom.sandbox.util;

import java.io.IOException;
import java.nio.file.*;

public class sessionUtil {

    static String defaultDataSet = "/Users/veeramadamanchi/Downloads/custom-sandbox/src/main/resources/data/default_session.json";
    static String destinationDir = "/Users/veeramadamanchi/Downloads/custom-sandbox/src/main/resources/clientsession";

    // Creates a new session file by copying the default dataset
    public static void createSessionFile(String clientName) throws IOException {
        Path sourcePath = Paths.get(defaultDataSet);
        Path sessionPath = Paths.get(destinationDir).resolve(clientName + "_session.json");

        Files.createDirectories(sessionPath.getParent());
        Files.copy(sourcePath, sessionPath, StandardCopyOption.REPLACE_EXISTING);
    }

    // Deletes the session file for the given client
    public static void deleteSessionFile(String clientName) throws IOException {
        Path sessionPath = Paths.get(destinationDir).resolve(clientName + "_session.json");

        if (Files.exists(sessionPath)) {
            Files.delete(sessionPath);
        }
    }
}

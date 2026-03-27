package org.example.flopbox.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.annotation.PostConstruct;
import org.example.flopbox.models.LogInDetails;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService {
    private final Map<String, String> users = new ConcurrentHashMap<>(); // username -> bcrypt password

    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final Path file = Path.of("data", "users.json");

    @PostConstruct
    public void loadFromDisk() {
        try {

            users.clear();


            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) return;

            Map<String, String> loaded = mapper.readValue(
                    Files.newBufferedReader(file),
                    new TypeReference<>() {
                    }
            );
            if (loaded != null) users.putAll(loaded);
        } catch (IOException e) {
            return;
        }
    }

    private synchronized void saveToDisk() {
        try {
            Files.createDirectories(file.getParent());
            mapper.writeValue(file.toFile(), users);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save users to " + file, e);
        }
    }

    public void register(LogInDetails login) {
        if (users.containsKey(login.username())) {
            throw new IllegalArgumentException("username exists");
        }
        String hash = BCrypt.hashpw(login.password(), BCrypt.gensalt());
        users.put(login.username(), hash);
        saveToDisk();
    }

    public boolean validateCredentials(LogInDetails login) {
        String hash = users.get(login.username());
        if (hash == null) return false;
        return BCrypt.checkpw(login.password(), hash);
    }
}

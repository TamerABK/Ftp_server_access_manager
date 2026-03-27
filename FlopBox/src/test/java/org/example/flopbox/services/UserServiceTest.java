package org.example.flopbox.services;

import org.example.flopbox.models.LogInDetails;
import org.junit.jupiter.api.*;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class UserServiceTest {

    private String oldUserDir;
    private Path tmpDir;

    @BeforeEach
    void setUp() throws Exception {
        oldUserDir = System.getProperty("user.dir");
        tmpDir = Files.createTempDirectory("flopbox-user-service-test-");
        System.setProperty("user.dir", tmpDir.toString());
    }

    @AfterEach
    void tearDown() {
        if (oldUserDir != null) System.setProperty("user.dir", oldUserDir);
    }

    @Test
    void register_thenValidateCredentials_true_false() {
        UserService svc = new UserService();
        svc.loadFromDisk();

        svc.register(new LogInDetails("alice2", "secret"));

        assertTrue(svc.validateCredentials(new LogInDetails("alice2", "secret")));
        assertFalse(svc.validateCredentials(new LogInDetails("alice", "wrong")));
        assertFalse(svc.validateCredentials(new LogInDetails("bob", "secret")));
    }

    @Test
    void register_duplicateUsername_throws() {
        UserService svc = new UserService();
        svc.register(new LogInDetails("alice", "secret"));

        assertThrows(IllegalArgumentException.class, () ->
                svc.register(new LogInDetails("alice", "other")));
    }

    @Test
    void register_persists_andLoadFromDisk_restoresUsers() {
        UserService svc1 = new UserService();
        svc1.register(new LogInDetails("alice", "secret"));

        UserService svc2 = new UserService();
        svc2.loadFromDisk();

        assertTrue(svc2.validateCredentials(new LogInDetails("alice", "secret")));
        assertFalse(svc2.validateCredentials(new LogInDetails("alice", "wrong")));
    }
}

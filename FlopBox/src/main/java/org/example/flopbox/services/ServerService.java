package org.example.flopbox.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import jakarta.annotation.PostConstruct;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.models.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static java.lang.Thread.sleep;

@Service
public class ServerService {

    private static final String ENC_PREFIX = "enc:gcm:";
    private static final int GCM_TAG_BITS = 128;
    private static final int GCM_IV_BYTES = 12;

    private final Map<String, List<Server>> store = new ConcurrentHashMap<>(); // username -> servers

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final Path file = Path.of("data", "servers.json");

    private final FtpClientProvider ftpProvider = new FtpClientProvider();

    private final SecureRandom secureRandom = new SecureRandom();
    private final SecretKey secretKey;

    public ServerService(@Value("${flopbox.server-password-key}") String base64Key) {

        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    @PostConstruct
    public void loadFromDisk() {
        try {
            store.clear();
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) return;

            Map<String, List<Server>> loaded = mapper.readValue(
                    Files.newBufferedReader(file),
                    new TypeReference<>() {}
            );

            if (loaded != null) store.putAll(loaded);

            for (List<Server> servers : store.values()) {
                if (servers == null) continue;
                for (Server s : servers) {
                    if (s == null) continue;
                    String pw = s.getPassword();
                    if (pw != null && pw.startsWith(ENC_PREFIX)) {
                        s.setPassword(decrypt(pw));
                    }
                }
            }
        } catch (IOException e) {
            return;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to decrypt server passwords", e);
        }
    }

    private synchronized void saveToDisk() {
        try {
            Files.createDirectories(file.getParent());

            Map<String, List<Server>> snapshot = new ConcurrentHashMap<>();
            for (Map.Entry<String, List<Server>> e : store.entrySet()) {
                List<Server> src = e.getValue();
                List<Server> copy = new ArrayList<>();

                if (src != null) {
                    for (Server s : src) {
                        if (s == null) continue;

                        Server persisted = new Server(
                                s.getAlias(),
                                s.getAddressString(),
                                s.getPort(),
                                s.getUsername(),
                                encrypt(s.getPassword())
                        );
                        copy.add(persisted);
                    }
                }

                snapshot.put(e.getKey(), copy);
            }

            mapper.writeValue(file.toFile(), snapshot);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to save servers to " + file, ex);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to encrypt server passwords", ex);
        }
    }

    public List<Server> listForUser(String username) {
        return store.getOrDefault(username, List.of());
    }

    public void addServerForUser(String username, Server s) {
        List<Server> list = store.computeIfAbsent(username, k -> new ArrayList<>());

        if (list.stream().anyMatch(existing -> existing.getAlias().equals(s.getAlias()))) {
            throw new IllegalArgumentException("alias exists for user");
        }

        list.add(s);

        saveToDisk();
    }

    public boolean deleteByAliasForUser(String username, String alias) {
        List<Server> list = store.get(username);
        if (list == null) return false;
        boolean removed = list.removeIf(s -> alias.equals(s.getAlias()));
        if (removed) saveToDisk();
        return removed;
    }

    public void updateServerForUser(String username, Server s) {
        List<Server> list = store.computeIfAbsent(username, k -> new ArrayList<>());
        list.removeIf(existing -> existing.getAlias().equals(s.getAlias()));
        list.add(s);
        saveToDisk();
    }

    public List<Server> findByAliasForUser(String username, String alias) {
        return store.getOrDefault(username, List.of()).stream()
                .filter(s -> alias.equals(s.getAlias()))
                .collect(Collectors.toList());
    }

    public List<String> findFilesFromServers(List<Server> servers, String filename) throws Exception {
        List<String> results = new ArrayList<>();
        if (servers == null || filename == null || filename.isBlank()) return results;

        for (Server server : servers) {
            FTPClient ftp = null;
            try {
                ftp = ftpProvider.connectAndLogin(server);
                searchRecursively(ftp, "/", filename, server.getAlias(), results);
            } finally {
                ftpProvider.disconnectQuietly(ftp);
            }
        }
        return results;
    }

    private void searchRecursively(
            FTPClient ftp,
            String dir,
            String targetFilename,
            String serverAlias,
            List<String> out
    ) throws Exception {


        sleep(100);
        String normalized = (dir == null || dir.isBlank()) ? "/" : dir;


        if (!ftp.changeWorkingDirectory(normalized)) {

            System.out.println("Cannot CWD into: " + normalized + " reply=" + ftp.getReplyCode());
            return;
        }

        FTPFile[] items = ftp.listFiles();
        if (items == null) {
            System.out.println("listFiles() returned null in: " + normalized + " reply=" + ftp.getReplyCode());
            return;
        }
        System.out.println(normalized);
        for (FTPFile item : items) {
            if (item == null) continue;

            String name = item.getName();
            System.out.println("\t\t\t" + name);
            if (name == null || name.equals(".") || name.equals("..")) continue;

            String fullPath = normalized.endsWith("/") ? normalized + name : normalized + "/" + name;

            if ( name.equals(targetFilename)) {
                String type = item.isDirectory() ? "folders" : "files";
                out.add(serverAlias +"/"+ type + fullPath);
                continue;
            }


            if (item.isDirectory()) {
                searchRecursively(ftp, fullPath, targetFilename, serverAlias, out);

                if (!ftp.changeWorkingDirectory(normalized)) {
                    throw new IOException("Failed to return to directory: " + normalized);
                }
            }
        }
    }


    public String toString(String username) {
        List<Server> servers = listForUser(username);

        StringBuilder sb = new StringBuilder();
        sb.append("{\n\t'servers':\n\t[\n");
        for (Server s : servers) {
            sb.append("\t\t").append(s.toString()).append(",\n");
        }
        sb.append("\t]\n}");
        return sb.toString();
    }

    private String encrypt(String plaintext) throws GeneralSecurityException {
        if (plaintext == null || plaintext.isBlank()) return plaintext;
        if (plaintext.startsWith(ENC_PREFIX)) return plaintext;

        byte[] iv = new byte[GCM_IV_BYTES];
        secureRandom.nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        return ENC_PREFIX
                + Base64.getEncoder().encodeToString(iv)
                + ":"
                + Base64.getEncoder().encodeToString(ct);
    }

    private String decrypt(String encoded) throws GeneralSecurityException {
        if (encoded == null || encoded.isBlank()) return encoded;
        if (!encoded.startsWith(ENC_PREFIX)) return encoded;

        String rest = encoded.substring(ENC_PREFIX.length());
        String[] parts = rest.split(":", 2);
        if (parts.length != 2) throw new GeneralSecurityException("Invalid encrypted value");

        byte[] iv = Base64.getDecoder().decode(parts[0]);
        byte[] ct = Base64.getDecoder().decode(parts[1]);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] pt = cipher.doFinal(ct);

        return new String(pt, StandardCharsets.UTF_8);
    }


}

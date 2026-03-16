package org.example.flopbox.folders;

import org.example.flopbox.servers.Server;
import org.example.flopbox.services.SocketProvider;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

@Service
public class FolderService {

    private Socket controlSocket;
    private Socket dataSocket;
    private String currentPath;

    public FolderService() {
        this.controlSocket = null;
        this.dataSocket = null;
        this.currentPath = "/";
    }

    public String listFolder(Server server, LogInDetails logInDetails, String path) throws Exception {
        requestSocket(server, logInDetails);
        try {
            boolean ok = SocketProvider.sendCommand(controlSocket, "LIST " + path);
            if (!ok) {
                throw new Exception("LIST command rejected by server: " + server.getAlias());
            } else {
                this.currentPath = path;
                byte[] bytes = dataSocket.getInputStream().readAllBytes();
                return listToString(new String(bytes, StandardCharsets.UTF_8));
            }
        } finally {
            safeClose(controlSocket);
            safeClose(dataSocket);
        }
    }

    public boolean makeFolder(Server server, LogInDetails logInDetails, String path) throws Exception {
        requestSocket(server, logInDetails);
        try {
            boolean ok = SocketProvider.sendCommand(controlSocket, "MKD " + path);
            if (!ok) {
                return false;
            } else {
                return true;
            }
        } finally {
            safeClose(controlSocket);
            safeClose(dataSocket);
        }
    }

    public boolean renameFolder(Server server, LogInDetails logInDetails, String oldPath, String newPath) throws Exception {
        requestSocket(server, logInDetails);
        try {
            boolean rnfrOk = SocketProvider.sendCommand(controlSocket, "RNFR " + oldPath);
            if (!rnfrOk) {
                return false;
            }
            return SocketProvider.sendCommand(controlSocket, "RNTO " + newPath);
        } finally {
            safeClose(controlSocket);
            safeClose(dataSocket);
        }
    }


    public boolean deleteFolder(Server server, LogInDetails logInDetails, String path) throws Exception {
        requestSocket(server, logInDetails);
        try {
            boolean ok = SocketProvider.sendCommand(controlSocket, "RMD " + path);
            if (!ok) {
                return false;
            } else {
                return true;
            }
        } finally {
            safeClose(controlSocket);
            safeClose(dataSocket);
        }
    }

    private void requestSocket(Server server, LogInDetails logInDetails) throws Exception {
        this.controlSocket = SocketProvider.getSocket(server.getAddress(), server.getPort());
        boolean loggedIn = SocketProvider.login(controlSocket, logInDetails.getUsername(), logInDetails.getPassword());
        if (!loggedIn) {
            throw new Exception("Login failed for server: " + server.getAlias());
        }
        this.dataSocket = SocketProvider.passiveConnect(controlSocket);
    }

    private void safeClose(Socket s) {
        if (s == null) return;
        try {
            s.close();
        } catch (IOException ignore) {
        }
    }

    private String listToString(String listResponse) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n\t'content':\n\t[\n");
        String[] lines = listResponse.split("\\r?\\n");
        boolean first = true;
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            if (!first) sb.append(",");
            sb.append("\t\t{\"raw\":\"").append(escapeJson(line)).append("\"}\n");
            first = false;
        }
        sb.append("\t]\n}");
        return sb.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\': out.append("\\\\"); break;
                case '"': out.append("\\\""); break;
                case '\b': out.append("\\b"); break;
                case '\f': out.append("\\f"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        return out.toString();
    }
}

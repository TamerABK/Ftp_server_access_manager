package org.example.flopbox.files;

import org.example.flopbox.folders.LogInDetails;
import org.example.flopbox.servers.Server;
import org.example.flopbox.services.SocketProvider;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.Socket;
import java.net.URLConnection;
import java.util.Optional;

import static org.example.flopbox.services.SocketProvider.sendCommand;

@Service
public class FileService {

    private Socket controlSocket;
    private Socket dataSocket;


    public File getFile(Server server, LogInDetails login, String path) throws Exception {

        requestSocket(server,login);

        if (!sendCommand(controlSocket, "TYPE I")) {
            throw new Exception("Failed to set binary mode");
        }

        String response= SocketProvider.sendCommandWithResponse(controlSocket, "SIZE " + path);
        long contentLength = parseSizeResponse(response);

        InputStream in = SocketProvider.getFileInputStream(controlSocket,dataSocket , path);
        if (in == null) return null;

        String filename = extractFilename(path);
        Optional<String> contentType = Optional.ofNullable(guessContentType(filename));

        return new File(in, contentLength, filename, contentType);
    }

    private String extractFilename(String path) {
        if (path == null || path.isEmpty() || path.endsWith("/")) return "file";
        int last = path.lastIndexOf('/');
        return last >= 0 ? path.substring(last + 1) : path;
    }

    private String guessContentType(String filename) {
        return URLConnection.guessContentTypeFromName(filename);
    }

    private void requestSocket(Server server, LogInDetails logInDetails) throws Exception {
        this.controlSocket = SocketProvider.getSocket(server.getAddress(), server.getPort());
        boolean loggedIn = SocketProvider.login(controlSocket, logInDetails.getUsername(), logInDetails.getPassword());
        if (!loggedIn) {
            throw new Exception("Login failed for server: " + server.getAlias());
        }
        this.dataSocket = SocketProvider.passiveConnect(controlSocket);
    }

    private long parseSizeResponse(String response) {
        if (response == null || !response.startsWith("213 ")) {
            return -1;
        }
        String sizePart = response.substring(4).trim();
        try {
            return Long.parseLong(sizePart);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}

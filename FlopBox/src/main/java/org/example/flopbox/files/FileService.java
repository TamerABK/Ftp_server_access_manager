package org.example.flopbox.files;

import org.apache.commons.net.ftp.FTPClient;
import org.example.flopbox.folders.LogInDetails;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.servers.Server;
import org.example.flopbox.helpers.SocketProvider;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.net.URLConnection;
import java.util.Optional;

import static org.example.flopbox.helpers.SocketProvider.sendCommand;

@Service
public class FileService {

    private final FtpClientProvider ftpProvider = new FtpClientProvider();


    public File getFile(Server server, LogInDetails login, String path) throws Exception {

        FTPClient ftp = null;
        InputStream in;
        try {
            ftp = ftpProvider.connectAndLogin(server, login);

            long contentLength = Long.parseLong(ftp.getSize(path));

            in = ftp.retrieveFileStream(path);
            if (in == null) return null;
            String filename = extractFilename(path);
            java.util.Optional<String> contentType = java.util.Optional.ofNullable(guessContentType(filename));
            return new File(in, contentLength, filename, contentType);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean uploadFile(Server server, LogInDetails login, String path, InputStream fileContent) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server, login);
            return ftp.storeFile(path, fileContent);
        } finally {
            try { if (fileContent != null) fileContent.close(); } catch (Exception ignore) {}
            ftpProvider.disconnectQuietly(ftp);
        }
    }


    public boolean renameFile(Server server, LogInDetails logInDetails, String oldPath, String newPath) throws Exception {
        FTPClient ftp=null;
        try {
            ftp = ftpProvider.connectAndLogin(server, logInDetails);
            return ftp.rename(oldPath, newPath);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean deleteFile(Server server, LogInDetails login, String path) throws Exception {
        FTPClient ftp=null;
        try {
            ftp = ftpProvider.connectAndLogin(server, login);
            return ftp.deleteFile(path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }


    private String guessContentType(String filename) {
        return URLConnection.guessContentTypeFromName(filename);
    }



    private String extractFilename(String path) {
        if (path == null || path.isEmpty() || path.endsWith("/")) return "file";
        int last = path.lastIndexOf('/');
        return last >= 0 ? path.substring(last + 1) : path;
    }
}

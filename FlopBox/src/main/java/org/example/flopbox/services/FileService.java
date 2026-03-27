package org.example.flopbox.services;

import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.models.File;
import org.example.flopbox.models.Server;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URLConnection;

@Service
public class FileService {

    private final FtpClientProvider ftpProvider = new FtpClientProvider();

    public File getFile(Server server, String path) throws Exception {
        FTPClient ftp = null;
        InputStream in;
        try {
            ftp = ftpProvider.connectAndLogin(server);

            long contentLength = tryGetSize(ftp, path);

            in = ftp.retrieveFileStream(path);
            if (in == null) return null;

            String filename = extractFilename(path);
            java.util.Optional<String> contentType =
                    java.util.Optional.ofNullable(guessContentType(filename));

            return new File(in, contentLength, filename, contentType);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean uploadFile(Server server, String path, InputStream fileContent) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return ftp.storeFile(path, fileContent);
        } finally {
            try { if (fileContent != null) fileContent.close(); } catch (Exception ignore) {}
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean renameFile(Server server, String oldPath, String newPath) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return ftp.rename(oldPath, newPath);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean deleteFile(Server server, String path) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return ftp.deleteFile(path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }


    private long tryGetSize(FTPClient ftp, String path) throws Exception {
        String sizeStr = ftp.getSize(path);
        if (sizeStr != null && !sizeStr.isBlank()) {
            try {
                return Long.parseLong(sizeStr.trim());
            } catch (NumberFormatException ignore) {
                return 0;
            }
        }
        return -1;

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

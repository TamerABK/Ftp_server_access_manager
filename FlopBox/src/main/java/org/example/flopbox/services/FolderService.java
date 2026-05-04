package org.example.flopbox.services;

import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.models.Server;
import org.springframework.stereotype.Service;

import java.util.StringJoiner;

import static org.apache.commons.lang3.StringEscapeUtils.escapeJson;

@Service
public class FolderService {

    private final FtpClientProvider ftpProvider = new FtpClientProvider();

    public String listFolder(Server server, String path) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return listToString(ftp, path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean makeFolder(Server server, String path) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return ftp.makeDirectory(path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean renameFolder(Server server, String oldPath, String newPath) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return ftp.rename(oldPath, newPath);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean deleteFolder(Server server, String path) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server);
            return deleteRecursively(ftp, path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    private boolean deleteRecursively(FTPClient ftp, String path) throws Exception {
        FTPFile[] entries = ftp.listFiles(path);

        if (entries != null) {
            for (FTPFile e : entries) {
                String name = e.getName();
                if (".".equals(name) || "..".equals(name)) continue;

                String childPath = path.endsWith("/") ? (path + name) : (path + "/" + name);

                if (e.isDirectory()) {
                    if (!deleteRecursively(ftp, childPath)) return false;
                } else {
                    if (!ftp.deleteFile(childPath)) return false;
                }
            }
        }

        return ftp.removeDirectory(path);
    }

    private String listToString(FTPClient ftp, String path) throws Exception {
        FTPFile[] files = ftp.listFiles(path);
        StringJoiner sj = new StringJoiner(",", "{\"content\":[", "]}");
        if (files != null) {
            for (FTPFile f : files) {
                String nameEscaped = escapeJson(f.getName());
                String type = f.isDirectory() ? "dir" : (f.isSymbolicLink() ? "link" : "file");

                String user = f.getUser() == null ? "" : escapeJson(f.getUser());
                String group = f.getGroup() == null ? "" : escapeJson(f.getGroup());
                String link = f.getLink() == null ? "" : escapeJson(f.getLink());

                String modified = (f.getTimestamp() == null) ? "" : f.getTimestamp().toInstant().toString();

                sj.add("{"
                        + "\"name\":\"" + nameEscaped + "\","
                        + "\"type\":\"" + type + "\","
                        + "\"size\":" + f.getSize() + ","
                        + "\"user\":\"" + user + "\","
                        + "\"group\":\"" + group + "\","
                        + "\"modified\":\"" + modified + "\","
                        + "\"link\":\"" + link + "\","
                        + "\"permissions\":{"
                        + "\"user\":\"" + permTriplet(f, FTPFile.USER_ACCESS) + "\","
                        + "\"group\":\"" + permTriplet(f, FTPFile.GROUP_ACCESS) + "\","
                        + "\"world\":\"" + permTriplet(f, FTPFile.WORLD_ACCESS) + "\""
                        + "}"
                        + "}\n");
            }
        }
        return sj.toString();
    }

    private static String permTriplet(FTPFile f, int access) {
        char r = f.hasPermission(access, FTPFile.READ_PERMISSION) ? 'r' : '-';
        char w = f.hasPermission(access, FTPFile.WRITE_PERMISSION) ? 'w' : '-';
        char x = f.hasPermission(access, FTPFile.EXECUTE_PERMISSION) ? 'x' : '-';
        return "" + r + w + x;
    }
}

package org.example.flopbox.folders;

import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.servers.Server;
import org.example.flopbox.helpers.SocketProvider;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.StringJoiner;

@Service
public class FolderService {

    private final FtpClientProvider ftpProvider = new FtpClientProvider();


    public String listFolder(Server server, LogInDetails logInDetails, String path) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server, logInDetails);
            return listToString(ftp, path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean makeFolder(Server server, LogInDetails logInDetails, String path) throws Exception {
        FTPClient ftp = null;
        try {
            ftp = ftpProvider.connectAndLogin(server, logInDetails);
            return ftp.makeDirectory(path);
        } finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }

    public boolean renameFolder(Server server, LogInDetails logInDetails, String oldPath, String newPath) throws Exception {
        FTPClient ftp = null;
        try{
            ftp=ftpProvider.connectAndLogin(server, logInDetails);
            return ftp.rename(oldPath, newPath);
        }finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }


    public boolean deleteFolder(Server server, LogInDetails logInDetails, String path) throws Exception {
        FTPClient ftp = null;
        try{
            ftp=ftpProvider.connectAndLogin(server, logInDetails);
            return ftp.removeDirectory(path);
        }finally {
            ftpProvider.disconnectQuietly(ftp);
        }
    }




    private String listToString(FTPClient ftp, String path) throws Exception {
        FTPFile[] files = ftp.listFiles(path);
        StringJoiner sj = new StringJoiner(",", "{\"content\":[", "]}");
        if (files != null) {
            for (FTPFile f : files) {
                String nameEscaped = f.getName().replace("\\", "\\\\").replace("\"", "\\\"");
                sj.add("{\"name\":\"" + nameEscaped + "\",\"type\":\"" + (f.isDirectory() ? "dir" : "file") + "\"}");
            }
        }
        return sj.toString();
    }


}

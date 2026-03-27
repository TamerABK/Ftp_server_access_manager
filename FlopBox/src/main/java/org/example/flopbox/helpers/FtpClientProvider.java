
package org.example.flopbox.helpers;

import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.example.flopbox.models.LogInDetails;
import org.example.flopbox.models.Server;

import java.net.InetAddress;


public class FtpClientProvider {



    public FTPClient connectAndLogin(Server server) throws Exception {
        FTPClient ftp = new FTPClient();
        InetAddress addr = server.getAddress();
        ftp.connect(addr.getHostAddress(), server.getPort());
        if (!ftp.isConnected() || !ftp.login(server.getUsername(), server.getPassword())) {
            try { ftp.disconnect(); } catch (Exception ignore) {}
            throw new Exception("FTP connect/login failed for: " + server.getAlias());
        }
        ftp.enterLocalPassiveMode();
        ftp.setFileType(FTP.BINARY_FILE_TYPE);
        return ftp;
    }



    public void disconnectQuietly(FTPClient ftp) {
        if (ftp == null) return;
        try {
            if (ftp.isConnected()) {
                try { ftp.logout(); } catch (Exception ignore) {}
                ftp.disconnect();
            }
        } catch (Exception ignore) {}
    }
}

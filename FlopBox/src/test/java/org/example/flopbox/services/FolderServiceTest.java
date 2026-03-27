package org.example.flopbox.services;

import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPFile;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.models.Server;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class FolderServiceTest {

    private static void injectFtpProvider(FolderService svc, FtpClientProvider provider) throws Exception {
        Field f = FolderService.class.getDeclaredField("ftpProvider");
        f.setAccessible(true);
        f.set(svc, provider);
    }

    private static Server anyServer() {
        return new Server("a", "h", 21, "u", "p");
    }



    @Test
    void makeFolder_delegatesToFtp_makeDirectory() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.makeDirectory("/new")).thenReturn(true);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FolderService svc = new FolderService();
        injectFtpProvider(svc, provider);

        assertTrue(svc.makeFolder(anyServer(), "/new"));
        verify(ftp).makeDirectory("/new");
        verify(provider).disconnectQuietly(ftp);
    }

    @Test
    void renameFolder_delegatesToFtp_rename() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.rename("/old", "/new")).thenReturn(true);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FolderService svc = new FolderService();
        injectFtpProvider(svc, provider);

        assertTrue(svc.renameFolder(anyServer(), "/old", "/new"));
        verify(ftp).rename("/old", "/new");
        verify(provider).disconnectQuietly(ftp);
    }

    @Test
    void deleteFolder_delegatesToFtp_removeDirectory() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.removeDirectory("/x")).thenReturn(true);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FolderService svc = new FolderService();
        injectFtpProvider(svc, provider);

        assertTrue(svc.deleteFolder(anyServer(), "/x"));
        verify(ftp).removeDirectory("/x");
        verify(provider).disconnectQuietly(ftp);
    }
}

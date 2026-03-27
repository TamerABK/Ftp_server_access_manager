package org.example.flopbox.services;

import org.apache.commons.net.ftp.FTPClient;
import org.example.flopbox.helpers.FtpClientProvider;
import org.example.flopbox.models.File;
import org.example.flopbox.models.Server;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class FileServiceTest {

    private static void injectFtpProvider(FileService svc, FtpClientProvider provider) throws Exception {
        Field f = FileService.class.getDeclaredField("ftpProvider");
        f.setAccessible(true);
        f.set(svc, provider);
    }

    private static Server anyServer() {
        return new Server("a", "h", 21, "u", "p");
    }

    @Test
    void uploadFile_delegatesToFtp_storeFile_andClosesStream_andDisconnects() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.storeFile(eq("/x.bin"), any(InputStream.class))).thenReturn(true);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FileService svc = new FileService();
        injectFtpProvider(svc, provider);

        ByteArrayInputStream in = spy(new ByteArrayInputStream(new byte[]{1, 2, 3}));
        boolean ok = svc.uploadFile(anyServer(), "/x.bin", in);

        assertTrue(ok);
        verify(ftp).storeFile(eq("/x.bin"), any(InputStream.class));
        verify(provider).disconnectQuietly(ftp);
        verify(in).close();
    }

    @Test
    void renameFile_delegatesToFtp_rename() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.rename("/old.txt", "/new.txt")).thenReturn(true);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FileService svc = new FileService();
        injectFtpProvider(svc, provider);

        assertTrue(svc.renameFile(anyServer(), "/old.txt", "/new.txt"));
        verify(ftp).rename("/old.txt", "/new.txt");
        verify(provider).disconnectQuietly(ftp);
    }

    @Test
    void deleteFile_delegatesToFtp_deleteFile() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.deleteFile("/x.txt")).thenReturn(true);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FileService svc = new FileService();
        injectFtpProvider(svc, provider);

        assertTrue(svc.deleteFile(anyServer(), "/x.txt"));
        verify(ftp).deleteFile("/x.txt");
        verify(provider).disconnectQuietly(ftp);
    }

    @Test
    void getFile_whenRetrieveFileStreamNull_returnsNull() throws Exception {
        FTPClient ftp = mock(FTPClient.class);
        when(ftp.getSize("/missing.bin")).thenReturn("0");
        when(ftp.retrieveFileStream("/missing.bin")).thenReturn(null);

        FtpClientProvider provider = mock(FtpClientProvider.class);
        when(provider.connectAndLogin(any(Server.class))).thenReturn(ftp);

        FileService svc = new FileService();
        injectFtpProvider(svc, provider);

        File f = svc.getFile(anyServer(), "/missing.bin");
        assertNull(f);

        verify(ftp).getSize("/missing.bin");
        verify(ftp).retrieveFileStream("/missing.bin");
        verify(provider).disconnectQuietly(ftp);
    }
}

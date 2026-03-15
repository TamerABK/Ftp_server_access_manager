package org.example.flopbox.services.connection;

import org.example.flopbox.services.SocketProvider;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.Socket;

import static org.junit.jupiter.api.Assertions.*;

public class SocketProviderTest {

    @Test
    public void testLoginAndPassiveConnectWithFreeFtpServer() throws Exception {

        String host = "ftp.free.fr";
        int port = 21;

        Socket control = SocketProvider.getSocket(InetAddress.getByName(host), port);
        try {
            boolean loggedIn = SocketProvider.login(control, "anonymous", System.getProperty("user.name", "anonymous") + "@example.com");
            assertTrue(loggedIn, "Expected login to succeed on the test FTP server");

            Socket dataSocket = SocketProvider.passiveConnect(control);
            try {
                assertNotNull(dataSocket);
                assertTrue(dataSocket.isConnected(), "Expected data socket to be connected after PASV");
            } finally {
                try { dataSocket.close(); } catch (Exception ignore) {}
            }
        } finally {
            try { control.close(); } catch (Exception ignore) {}
        }
    }

}

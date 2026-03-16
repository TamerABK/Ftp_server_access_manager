package org.example.flopbox.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class SocketProvider {

    public static Socket getSocket(InetAddress address, int port) throws Exception {
        return new Socket(address, port);
    }

    public static boolean login(Socket socket, String username, String password) throws Exception {
        OutputStream out = socket.getOutputStream();
        InputStream in = socket.getInputStream();
        readResponseLine(in);

        String userCommand = "USER " + username + "\r\n";
        out.write(userCommand.getBytes(StandardCharsets.UTF_8));
        out.flush();
        String userResponseLine = readResponseLine(in);
        int userCode = parseResponseCode(userResponseLine);
        if (userCode != 331) {
            return false;
        }

        String passCommand = "PASS " + password + "\r\n";
        out.write(passCommand.getBytes(StandardCharsets.UTF_8));
        out.flush();
        String passResponseLine = readResponseLine(in);
        int passCode = parseResponseCode(passResponseLine);

        return passCode == 230;
    }

    public static Socket passiveConnect(Socket controlSocket) throws Exception {
        var out = controlSocket.getOutputStream();
        var in = controlSocket.getInputStream();

        String pasvCommand = "PASV\r\n";
        out.write(pasvCommand.getBytes(StandardCharsets.UTF_8));
        out.flush();

        String response = readResponseLine(in);
        if (!response.startsWith("227")) {
            throw new Exception("Failed to enter passive mode: " + response);
        }

        int l = response.indexOf('(');
        int r = response.indexOf(')');
        if (l == -1 || r == -1 || r <= l + 1) {
            throw new Exception("Invalid PASV response: " + response);
        }

        String payload = response.substring(l + 1, r);
        String[] nums = payload.split(",");
        if (nums.length != 6) {
            throw new Exception("Invalid PASV address format: " + response);
        }

        String ipAddress = String.join(".", nums[0], nums[1], nums[2], nums[3]);
        int port = Integer.parseInt(nums[4].trim()) * 256 + Integer.parseInt(nums[5].trim());

        return new Socket(InetAddress.getByName(ipAddress), port);
    }

    public static boolean sendCommand(Socket controlSocket, String command) throws Exception {
        var out = controlSocket.getOutputStream();
        var in = controlSocket.getInputStream();

        out.write((command + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();

        String responseLine = readResponseLine(in);
        System.out.println(responseLine);
        int responseCode = parseResponseCode(responseLine);
        return responseCode >= 100 && responseCode < 300;
    }

    public static String sendCommandWithResponse(Socket controlSocket, String command) throws Exception {
        var out = controlSocket.getOutputStream();
        var in = controlSocket.getInputStream();

        out.write((command + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();

        String responseLine = readResponseLine(in);
        System.out.println(responseLine);
        return responseLine;
    }


    public static InputStream getFileInputStream(Socket controlSocket,Socket dataSocket,  String filePath) throws Exception {
        if (!sendCommand(controlSocket, "TYPE I")) {
            throw new Exception("Failed to set binary mode");
        }

        if (!sendCommand(controlSocket, "RETR " + filePath)) {
            dataSocket.close();
            return null;
        }
        return dataSocket.getInputStream();
    }

    private static String readResponseLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') break;
            if (b != '\r') sb.append((char) b);
        }
        return sb.toString().trim();
    }

    private static int parseResponseCode(String line) {
        if (line == null || line.isEmpty()) return -1;
        String[] parts = line.split(" ");
        String codeStr = parts.length > 0 ? parts[0] : "";
        try {
            return Integer.parseInt(codeStr);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}

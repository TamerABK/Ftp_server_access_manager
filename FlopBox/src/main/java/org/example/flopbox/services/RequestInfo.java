package org.example.flopbox.services;

import org.example.flopbox.servers.Server;

public  final class RequestInfo {
    private final String folderPath;
    private final Server server;

    public  RequestInfo(String folderPath, Server server) {
        this.folderPath = folderPath;
        this.server = server;
    }

    public String getFolderPath() {
        return folderPath;
    }

    public Server getServer() {
        return server;
    }
}
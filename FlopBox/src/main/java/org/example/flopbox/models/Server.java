package org.example.flopbox.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class Server {
    private String alias;
    private String address;
    private int port;

    private String username;
    private String password;

    @JsonCreator
    public Server(
            @JsonProperty("alias") String alias,
            @JsonProperty("address") String address,
            @JsonProperty("port") int port,
            @JsonProperty("username") String username,
            @JsonProperty("password") String password) {
        this.alias = alias;
        this.address = address;
        this.port = port;
        this.username = username;
        this.password = password;
    }

    public String getAlias() {
        return this.alias;
    }


    public InetAddress getAddress() {
        try {
            return InetAddress.getByName(address);
        } catch (UnknownHostException e) {
            throw new IllegalStateException("Invalid address: " + address, e);
        }
    }

    public String getAddressString() {
        return this.address;
    }

    public int getPort() {
        return port;
    }

    @Override
    public String toString() {
        return "{" +
                "'alias':'" + alias + '\'' +
                ", 'address':'" + address + '\'' +
                ", 'port':" + port +
                '}';
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}

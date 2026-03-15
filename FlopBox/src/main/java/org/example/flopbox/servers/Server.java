package org.example.flopbox.servers;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class Server {
    private String alias;
    private String address;
    private int port;

    @JsonCreator
    public Server(
            @JsonProperty("alias") String alias,
            @JsonProperty("address") String address,
            @JsonProperty("port") int port) {
        this.alias = alias;
        this.address = address;
        this.port = port;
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
}

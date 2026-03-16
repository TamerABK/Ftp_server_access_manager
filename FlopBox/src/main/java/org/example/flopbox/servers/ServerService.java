package org.example.flopbox.servers;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

@Service
public class ServerService {

    private final List<Server> servers;

    ServerService(){
        servers=new ArrayList<>();
    }

    public void addServer(Server server) {
        this.servers.add(server);
    }

    public List<Server> getServers() {
        return this.servers;
    }

    public void deleteByAlias(String alias) {
        servers.removeIf(s -> s.getAlias().equals(alias));
    }
    public void deleteByAddress(String address){
        servers.removeIf(s -> s.getAddressString().equals(address));
    }


    public Server getServerByAlias(String alias) {
        if (alias == null) return null;
        for (Server s : servers) {
            if (alias.equals(s.getAlias())) {
                return s;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        StringBuilder sb=new StringBuilder();
        sb.append("{\n\t'servers':\n\t[\n");
        for(Server s:servers) {
            sb.append("\t\t").append(s.toString()).append(",\n");
        }
        sb.append("\t]\n}");
        return sb.toString();
    }

}

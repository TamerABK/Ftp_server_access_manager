package org.example.flopbox.servers;

import org.springframework.stereotype.Service;

import java.io.IOException;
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

    public void deleteServer(String alias) {
        servers.removeIf(s -> s.getAlias().equals(alias));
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
        sb.append("[\n");
        for(Server s:servers) {
            sb.append(s.toString()).append(",\n");
        }
        sb.append("]");
        return sb.toString();
    }

}

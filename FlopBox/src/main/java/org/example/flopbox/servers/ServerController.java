package org.example.flopbox.servers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/servers")
public class ServerController {

        @Autowired
        private ServerService serverService;

        @PostMapping("/add")
        public void addServer(@RequestBody Server server) {
            try {
                serverService.addServer(server);
                System.out.println("Added server: " + server.toString());
            }catch (Exception e){
                System.out.println("Failed to add server: " + e.getMessage());
            }
        }

        @GetMapping("/")
        public String getServers() {
            return serverService.toString() ;
        }


        @PutMapping("/update")
        public void updateServer(@RequestBody Server server) {
            serverService.deleteServer(server.getAlias());
            serverService.addServer(server);
        }

        @DeleteMapping("/delete")
        public void deleteServer(@RequestBody String alias) {
            serverService.deleteServer(alias);
        }

}

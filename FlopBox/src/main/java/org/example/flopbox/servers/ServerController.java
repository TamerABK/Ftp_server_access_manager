package org.example.flopbox.servers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/servers")
public class ServerController {

        @Autowired
        private ServerService serverService;

        @PostMapping("/")
        public ResponseEntity<String> addServer(@RequestBody Server server) {
            try {
                serverService.addServer(server);
                return ResponseEntity.ok().body("{\"message\":\"server added successfully\"}");
            }catch (Exception e){
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("{\"error\":\"failed to add server: " + e.getMessage() + "\"}");
            }
        }

        @GetMapping("/")
        public ResponseEntity<String> getServers() {
            return ResponseEntity.ok().body(serverService.toString()) ;
        }


        @PutMapping("/")
        public ResponseEntity<String> updateServer(@RequestBody Server server) {
            serverService.deleteByAddress(server.getAlias());
            serverService.deleteByAddress(server.getAddressString());
            serverService.addServer(server);
            return ResponseEntity.ok().body("{\"message\":\"server updated successfully\"}");
        }

        @DeleteMapping("/{alias}")
        public ResponseEntity<String>  deleteServer(@PathVariable String alias) {

            serverService.deleteByAlias(alias);
            return ResponseEntity.ok().body("{\"message\":\"server deleted successfully\"}");
        }

}

package org.example.flopbox.files;

import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.folders.FolderService;
import org.example.flopbox.folders.LogInDetails;
import org.example.flopbox.servers.Server;
import org.example.flopbox.servers.ServerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.io.OutputStream;

@RestController
@RequestMapping("/servers/{alias}/files")
public class FileController {

   @Autowired
   private FileService fileService;
   @Autowired
   private ServerService serverService;
   @Autowired
   private FolderService folderService;

    @GetMapping("/**")
    public ResponseEntity<StreamingResponseBody> getFile(@PathVariable("alias") String alias,
                                                         HttpServletRequest request,
                                                         @RequestBody LogInDetails logInDetails) throws Exception {

        String pathWithinHandler = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String bestMatchPattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String relativePath = new AntPathMatcher().extractPathWithinPattern(bestMatchPattern, pathWithinHandler);

        String filePath = relativePath.isEmpty() ? "/" : relativePath;
        Server server = serverService.getServerByAlias(alias);
        if (server == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        File fr = fileService.getFile(server, logInDetails, filePath);
        if (fr == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        HttpHeaders headers = new HttpHeaders();
        fr.getContentType().ifPresent(ct -> headers.set(HttpHeaders.CONTENT_TYPE, ct));
        if (fr.getContentLength() >= 0) {
            headers.setContentLength(fr.getContentLength());
        }
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fr.getFilename() + "\"");

        StreamingResponseBody stream = (OutputStream out) -> {
            try (InputStream in = fr.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
        };

        return ResponseEntity.ok().headers(headers).body(stream);
    }


}

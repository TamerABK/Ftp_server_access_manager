package org.example.flopbox.files;

import jakarta.servlet.http.HttpServletRequest;
import org.example.flopbox.folders.LogInDetails;
import org.example.flopbox.servers.ServerService;
import org.example.flopbox.helpers.RequestInfo;
import org.example.flopbox.helpers.ResolveResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.io.OutputStream;

import static org.example.flopbox.folders.FolderController.getNewFolderPath;
import static org.example.flopbox.helpers.ResolveResult.resolveRequest;

@RestController
@RequestMapping("/servers/{alias}/files")
public class FileController {

   @Autowired
   private FileService fileService;
   @Autowired
   private ServerService serverService;


    @GetMapping("/**")
    public ResponseEntity<StreamingResponseBody> getFile(@PathVariable("alias") String alias,
                                                         HttpServletRequest request,
                                                         @RequestBody LogInDetails logInDetails) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return ResponseEntity.status(rr.getErrorResponse().getStatusCode()).body(null);
        RequestInfo info = rr.getInfo();

        File fr = fileService.getFile(info.getServer(), logInDetails, info.getFolderPath());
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



    @PostMapping(path = "/**", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> uploadFile(@PathVariable("alias") String alias,
                                             HttpServletRequest request,
                                             @RequestPart("login") LogInDetails logInDetails,
                                             @RequestPart("file") MultipartFile file) throws Exception {
        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = fileService.uploadFile(info.getServer(), logInDetails, info.getFolderPath(), file.getInputStream());
        if (ok) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("{\"message\":\"file uploaded successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("{\"error\":\"failed to upload file no right permissions or file already exists\"}");
        }
    }




    @PutMapping("/**")
    public ResponseEntity<String> updateFile(@PathVariable("alias") String alias,
                                             HttpServletRequest request,
                                             @RequestBody LogInDetails logInDetails) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        String extra = logInDetails.getExtra();
        if (extra == null || extra.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("{\"error\":\"missing or empty extra field\"}");
        }

        String newFolderPath = getNewFolderPath(info.getFolderPath(), extra);

        boolean ok = fileService.renameFile(info.getServer(), logInDetails, info.getFolderPath(), logInDetails.getExtra());

        if (ok) {
            return ResponseEntity.ok("{\"message\":\"file renamed successfully\",\"newPath\":\"" + newFolderPath + "\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to rename file no right permissions or file doesn't exist\"}");
        }


    }


    @DeleteMapping("/**")
    public ResponseEntity<String> deleteFile(@PathVariable("alias") String alias,
                                             HttpServletRequest request,
                                             @RequestBody LogInDetails logInDetails) throws Exception {

        ResolveResult rr = resolveRequest(alias, request, serverService);
        if (rr.getErrorResponse() != null) return rr.getErrorResponse();
        RequestInfo info = rr.getInfo();

        boolean ok = fileService.deleteFile(info.getServer(), logInDetails, info.getFolderPath());
        if (ok) {
            return ResponseEntity.ok("{\"message\":\"file deleted successfully\"}");
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"failed to delete file no right permissions or file does not exist\"}");
        }

    }

}

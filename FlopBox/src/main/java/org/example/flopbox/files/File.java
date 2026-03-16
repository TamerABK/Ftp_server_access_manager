package org.example.flopbox.files;

import java.io.InputStream;
import java.util.Optional;

public class File {

    private final InputStream inputStream;
    private final long contentLength; // -1 if unknown
    private final String filename;
    private final Optional<String> contentType;

    public File(InputStream inputStream, long contentLength, String filename, Optional<String> contentType) {
        this.inputStream = inputStream;
        this.contentLength = contentLength;
        this.filename = filename;
        this.contentType = contentType;
    }

    public InputStream getInputStream() {
        return inputStream;
    }

    public long getContentLength() {
        return contentLength;
    }

    public String getFilename() {
        return filename;
    }

    public Optional<String> getContentType() {
        return contentType;
    }

}

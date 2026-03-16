package org.example.flopbox.folders;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class LogInDetails {

    private String username;
    private String password;
    private String extra;

    @JsonCreator
    public LogInDetails(
            @JsonProperty("username") String username,
            @JsonProperty("password") String password,
            @JsonProperty(value = "extra", required = false) String extra)
    {
        this.username = username;
        this.password = password;
        this.extra = extra;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getExtra() {
        return extra;
    }

}

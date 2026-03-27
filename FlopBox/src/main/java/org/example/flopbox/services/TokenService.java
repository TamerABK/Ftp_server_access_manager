package org.example.flopbox.services;

import org.apache.commons.net.ntp.TimeStamp;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class TokenService {
    private final Map<String, String> tokenToUser = new ConcurrentHashMap<>(); // token -> username
    private final Map<String, TimeStamp> tokenExpiry = new ConcurrentHashMap<>(); // token -> expiry time
    private final long shiftMs = 30 * 60 * 1000; // 30 minutes

    public String createToken(String username) {
        String token = UUID.randomUUID().toString();
        tokenToUser.put(token, username);
        tokenExpiry.put(token, new TimeStamp(TimeStamp.getCurrentTime().getTime() + shiftMs));
        return token;
    }

    public String getUsernameForToken(String token) {
        return tokenToUser.get(token);
    }

    public void revoke(String token) {
        tokenToUser.remove(token);
        tokenExpiry.remove(token);
    }

    @Scheduled(cron = "0 * * * * *")
    private void removeExpiredTokens() {
        TimeStamp now = TimeStamp.getCurrentTime();

        for (String token : tokenExpiry.keySet()) {
            if (tokenExpiry.get(token).getTime() < now.getTime()) {
                revoke(token);
            }
        }
    }
}

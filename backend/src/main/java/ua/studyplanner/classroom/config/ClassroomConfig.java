package ua.studyplanner.classroom.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Base64;

@Component
public record ClassroomConfig(
 @Value("${google.classroom.client-id:${google.calendar.client-id:}}") String clientId,
 @Value("${google.classroom.client-secret:${google.calendar.client-secret:}}") String clientSecret,
 @Value("${google.calendar.encryption-key:}") String encryptionKey,
 @Value("${google.classroom.redirect-uri:http://127.0.0.1:5173/api/classroom/callback}") String redirectUri,
 @Value("${google.classroom.frontend-url:${google.calendar.frontend-url:http://127.0.0.1:5173/}}") String frontendUrl,
 @Value("${app.classroom.sync-interval-minutes:30}") int syncIntervalMinutes) {
 public boolean configured() {
  try { return !clientId.isBlank() && !clientSecret.isBlank() && Base64.getDecoder().decode(encryptionKey).length==32; }
  catch (IllegalArgumentException e) { return false; }
 }
}

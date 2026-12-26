package com.mediconnect.consultation.signaling;

import com.mediconnect.consultation.service.ConsultationService;
import com.mediconnect.consultation.service.ConsultationService.Admission;
import com.mediconnect.security.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SignalingHandler extends TextWebSocketHandler {
    private record Peer(UUID appointment, Jwt login, Admission grant, WebSocketSession socket) {}
    private final Map<WebSocketSession, Instant> pending = new ConcurrentHashMap<>();
    private final Map<WebSocketSession, Peer> peers = new ConcurrentHashMap<>();
    private final ConsultationService visits;
    private final CustomUserDetailsService accounts;
    private final JwtDecoder decoder;
    private final ObjectMapper json;
    private final String stun;
    private final String turn;
    private final String turnSecret;

    public SignalingHandler(ConsultationService visits, CustomUserDetailsService accounts,
            JwtDecoder decoder, ObjectMapper json, @Value("${STUN_URL:}") String stun,
            @Value("${TURN_URL:}") String turn, @Value("${TURN_SECRET:}") String turnSecret) {
        this.visits = visits;
        this.accounts = accounts;
        this.decoder = decoder;
        this.json = json;
        this.stun = stun;
        this.turn = turn;
        this.turnSecret = turnSecret;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession socket) {
        socket.setTextMessageSizeLimit(32768);
        pending.put(socket, Instant.now().plusSeconds(10));
    }

    @Override
    protected void handleTextMessage(WebSocketSession socket, TextMessage message) {
        try {
            JsonNode frame = json.readTree(message.getPayload());
            String type = frame.path("type").asString("");
            Peer source = peers.get(socket);
            if (source == null) {
                if (!type.equals("JOIN") || !pending.containsKey(socket)) throw new IllegalArgumentException();
                var jwt = decoder.decode(frame.path("token").asString());
                accounts.authenticate(jwt);
                var visit = UUID.fromString(frame.path("appointmentId").asString());
                var grant = visits.authorizeSocket(visit, UUID.fromString(jwt.getSubject()),
                        frame.path("roomToken").asString());
                admit(new Peer(visit, jwt, grant, socket));
                return;
            }
            if (type.equals("REAUTH")) {
                Jwt refreshed = decoder.decode(frame.path("token").asString());
                accounts.authenticate(refreshed);
                if (!refreshed.getSubject().equals(source.login().getSubject())) throw new IllegalArgumentException();
                peers.replace(socket, source, new Peer(source.appointment(), refreshed, source.grant(), socket));
                return;
            }
            boolean allowed = switch (type) {
                case "OFFER" -> source.grant().doctor();
                case "ANSWER" -> !source.grant().doctor();
                case "ICE" -> true;
                default -> false;
            };
            if (!allowed || !frame.path("data").isObject()) throw new IllegalArgumentException();
            Peer recipient = counterpart(source);
            if (recipient != null) {
                send(recipient, Map.of("type", type, "data", frame.get("data")));
            }
        } catch (Exception rejected) {
            close(socket, CloseStatus.POLICY_VIOLATION);
        }
    }

    // A room holds one socket per role. The client cannot supply a destination.
    private synchronized void admit(Peer peer) throws Exception {
        if (pending.remove(peer.socket()) == null || !peer.socket().isOpen()) return;
        for (var existing : peers.values()) {
            if (existing.grant().room().equals(peer.grant().room())
                    && existing.grant().doctor() == peer.grant().doctor()) {
                close(peer.socket(), new CloseStatus(4009, "Already joined"));
                return;
            }
        }
        send(peer, Map.of("type", "JOINED", "iceServers", iceServers()));
        peers.put(peer.socket(), peer);
        var other = counterpart(peer);
        if (other != null) {
            // One designated offerer avoids simultaneous negotiations.
            send(peer.grant().doctor() ? other : peer, Map.of("type", "READY"));
            send(peer.grant().doctor() ? peer : other, Map.of("type", "READY"));
        }
    }

    private Peer counterpart(Peer source) {
        return peers.values().stream().filter(p -> p.grant().room().equals(source.grant().room())
                && p.grant().doctor() != source.grant().doctor()).findFirst().orElse(null);
    }

    private List<Map<String, String>> iceServers() throws Exception {
        List<Map<String, String>> servers = new ArrayList<>();
        if (!stun.isBlank()) servers.add(Map.of("urls", stun));
        if (!turn.isBlank() && !turnSecret.isBlank()) {
            // Coturn REST credentials expire. The shared secret stays on the server.
            String name = Instant.now().plusSeconds(3600).getEpochSecond() + ":" + UUID.randomUUID();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(turnSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            String password = Base64.getEncoder().encodeToString(mac.doFinal(name.getBytes(StandardCharsets.UTF_8)));
            servers.add(Map.of("urls", turn, "username", name, "credential", password));
        }
        return servers;
    }

    private void send(Peer peer, Object payload) throws IOException {
        synchronized (peer.socket()) {
            if (peer.socket().isOpen()) peer.socket().sendMessage(new TextMessage(json.writeValueAsString(payload)));
        }
    }

    private void close(WebSocketSession socket, CloseStatus status) {
        try { socket.close(status); } catch (IOException ignored) { /* Disconnected. */ }
    }

    @Override
    public synchronized void afterConnectionClosed(WebSocketSession socket, CloseStatus status) throws IOException {
        pending.remove(socket);
        Peer left = peers.remove(socket);
        if (left != null) {
            Peer other = counterpart(left);
            if (other != null) send(other, Map.of("type", "LEFT"));
        }
    }

    // A short room ticket authorizes admission only. Continue to check the live visit and revocation.
    @Scheduled(fixedDelay = 5000)
    public void checkConnections() {
        var now = Instant.now();
        pending.forEach((socket, deadline) -> {
            if (now.isAfter(deadline) && pending.remove(socket, deadline)) close(socket, CloseStatus.POLICY_VIOLATION);
        });
        peers.forEach((socket, peer) -> {
            try {
                if (!now.isBefore(peer.login().getExpiresAt())) {
                    if (peers.get(socket) == peer) close(socket, CloseStatus.POLICY_VIOLATION);
                    return;
                }
                accounts.authenticate(peer.login());
                if (!now.isBefore(peer.grant().until())) {
                    close(socket, new CloseStatus(4001, "Window closed"));
                    return;
                }
                var state = visits.socketStatus(peer.appointment(), UUID.fromString(peer.login().getSubject()),
                        peer.grant().room());
                switch (state) {
                    case ENDED, FAILED -> close(socket, new CloseStatus(4000, state.name()));
                    // Keep the signaling connection active while media travels peer to peer.
                    default -> {
                        synchronized (socket) {
                            if (socket.isOpen()) socket.sendMessage(new PingMessage());
                        }
                    }
                }
            } catch (RuntimeException | IOException denied) {
                close(socket, CloseStatus.POLICY_VIOLATION);
            }
        });
    }
}

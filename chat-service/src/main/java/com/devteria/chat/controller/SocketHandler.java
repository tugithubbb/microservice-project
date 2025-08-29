package com.devteria.chat.controller;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.corundumstudio.socketio.annotation.OnConnect;
import com.corundumstudio.socketio.annotation.OnDisconnect;
import com.devteria.chat.dto.request.IntrospectRequest;
import com.devteria.chat.entity.WebSocketSession;
import com.devteria.chat.repository.httpclient.IdentityClient;
import com.devteria.chat.service.IdentityService;
import com.devteria.chat.service.WebSocketService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE,makeFinal = true)
public class SocketHandler {
    SocketIOServer socketIOServer;
    IdentityService identityService;
    WebSocketService webSocketService;
    @OnConnect
    public void clientConnected(SocketIOClient client){
        // Get token from request param
        String token = client.getHandshakeData().getSingleUrlParam("token");
        // Verify Token
        var introspectResponse =  identityService.introspect(IntrospectRequest.builder()
                .token(token)
                .build());
        //If Token is invalid disconnected
        if(introspectResponse.isValid()){
            log.info("Client connected: {}, {}",client.getSessionId(),token );
            // Persist websocket
            WebSocketSession webSocketSession = WebSocketSession.builder()
                    .socketSessionId(client.getSessionId().toString())
                    .userId(introspectResponse.getUserId())
                    .createdAt(Instant.now())
                    .build();
           webSocketSession = webSocketService.create(webSocketSession);
           log.info("WebSocketSessiom created with id :", webSocketSession.getId());
        }else {
            log.error("Client disconnected: {}",client.getSessionId());
            client.disconnect();
        }
    }
    @OnDisconnect
    public void clientDisconnected(SocketIOClient client){
        log.info("Client disconnected: {}",client.getSessionId());
        webSocketService.delete(client.getSessionId().toString());
    }
    @PostConstruct
    public void startServer(){
        socketIOServer.start();
        socketIOServer.addListeners(this);
        log.info("Socket server started");
    }
    @PreDestroy
    public void stopServer(){
        socketIOServer.stop();
        log.info("Socket server stopped");
    }
}

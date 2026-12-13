package com.voidgame;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
@Configuration @EnableWebSocket public class SocketConfig implements WebSocketConfigurer {
 private final RoomSocketHandler handler; public SocketConfig(RoomSocketHandler h){handler=h;}
 public void registerWebSocketHandlers(WebSocketHandlerRegistry r){r.addHandler(handler,"/ws").setAllowedOriginPatterns("*");}
}

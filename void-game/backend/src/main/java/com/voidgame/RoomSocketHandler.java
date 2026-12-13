package com.voidgame;
import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.*; import java.util.concurrent.*;
@Component public class RoomSocketHandler extends TextWebSocketHandler {
 private final ObjectMapper json=new ObjectMapper();
 private final Map<String,Set<WebSocketSession>> rooms=new ConcurrentHashMap<>();
 private final Map<String,String> roomOf=new ConcurrentHashMap<>();
 private final Map<String,Map<String,Map<String,Object>>> profiles=new ConcurrentHashMap<>();
 @Override public void afterConnectionClosed(WebSocketSession s, CloseStatus status){ leave(s); }
 @Override protected void handleTextMessage(WebSocketSession s, TextMessage msg) throws Exception {
  JsonNode n=json.readTree(msg.getPayload()); String type=n.path("type").asText();
  if(type.equals("join")){
   String room=n.path("room").asText("VOID").toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]",""); if(room.isBlank())room="VOID";
   leave(s); Set<WebSocketSession> set=rooms.computeIfAbsent(room,k->ConcurrentHashMap.newKeySet());
   if(set.size()>=10){send(s,Map.of("type","error","message","This room is full (maximum 10 players)."));return;}
   Map<String,Object> profile=new HashMap<>(); profile.put("id",s.getId()); profile.put("name",n.path("name").asText("Explorer")); profile.put("gender",n.path("gender").asText("Prefer not to say")); profile.put("colour",n.path("colour").asText("#69d9ff"));
   Map<String,Map<String,Object>> roster=profiles.computeIfAbsent(room,k->new ConcurrentHashMap<>());
   List<Map<String,Object>> existing=new ArrayList<>(roster.values()); roomOf.put(s.getId(),room); roster.put(s.getId(),profile); set.add(s);
   send(s,Map.of("type","joined","room",room,"id",s.getId(),"roster",existing));
   broadcast(room,Map.of("type","player_joined","player",profile),s);
   broadcast(room,Map.of("type","system","message",profile.get("name")+" entered The Void."),s);
   broadcast(room,Map.of("type","count","count",set.size()),null);
  } else {
   String room=roomOf.get(s.getId()); if(room==null)return;
   if(type.equals("signal")){
    String target=n.path("target").asText(); Map<String,Object> relay=json.convertValue(n,Map.class); relay.put("from",s.getId());
    for(WebSocketSession peer:rooms.getOrDefault(room,Set.of()))if(peer.getId().equals(target))send(peer,relay);
   } else if(type.equals("chat")){
    String safe=n.path("message").asText("");if(safe.length()>300)safe=safe.substring(0,300);
    broadcast(room,Map.of("type","chat","name",n.path("name").asText("Player"),"message",safe),null);
   } else if(type.equals("event"))broadcast(room,Map.of("type","event","event",n.path("event").asText("")),null);
  }
 }
 private void leave(WebSocketSession s){String r=roomOf.remove(s.getId());if(r!=null){Set<WebSocketSession> set=rooms.get(r);if(set!=null){set.remove(s);Map<String,Map<String,Object>> roster=profiles.get(r);Map<String,Object> gone=roster==null?null:roster.remove(s.getId());if(gone!=null)broadcast(r,Map.of("type","player_left","id",s.getId(),"name",gone.get("name")),null);broadcast(r,Map.of("type","count","count",set.size()),null);if(set.isEmpty()){rooms.remove(r);profiles.remove(r);}}}}
 private void broadcast(String r,Object o,WebSocketSession except){for(WebSocketSession p:rooms.getOrDefault(r,Set.of()))if(p.isOpen()&&p!=except)send(p,o);}
 private void send(WebSocketSession s,Object o){try{if(s.isOpen())s.sendMessage(new TextMessage(json.writeValueAsString(o)));}catch(Exception ignored){}}
}

package com.edoc.doc.websocket;

import com.edoc.common.config.LoginUser;
import com.edoc.common.util.JwtUtil;
import com.edoc.doc.entity.DocInfo;
import com.edoc.doc.entity.DocOperation;
import com.edoc.doc.service.DocService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class DocWebSocketHandler extends TextWebSocketHandler {

    private final JwtUtil jwtUtil;
    private final DocService docService;
    private final ObjectMapper mapper = new ObjectMapper();

    // docId -> Set<WebSocketSession>
    private final Map<String, Set<WebSocketSession>> rooms = new ConcurrentHashMap<>();
    // session -> {userId, userName, docId}
    private final Map<WebSocketSession, Map<String, String>> sessionInfo = new ConcurrentHashMap<>();

    public DocWebSocketHandler(JwtUtil jwtUtil, DocService docService) {
        this.jwtUtil = jwtUtil;
        this.docService = docService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String docId = extractDocId(session);
        String token = extractToken(session);
        if (token == null || !jwtUtil.validate(token)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        String userId = jwtUtil.getUserId(token);
        String userName = jwtUtil.parseToken(token).getIssuer();

        sessionInfo.put(session, Map.of("userId", userId, "userName", userName, "docId", docId));
        rooms.computeIfAbsent(docId, k -> ConcurrentHashMap.newKeySet()).add(session);

        // 发送初始化数据
        DocInfo doc = docService.getById(docId);
        Map<String, Object> init = new HashMap<>();
        init.put("type", "init");
        init.put("data", Map.of(
                "content", doc != null ? doc.getContent() : "",
                "version", doc != null ? doc.getVersion() : 1));
        session.sendMessage(new TextMessage(mapper.writeValueAsString(init)));

        // 广播在线用户列表
        broadcastUsers(docId);
        log.info("用户 {} 加入文档 {}", userName, docId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Map<String, Object> msg = mapper.readValue(message.getPayload(), Map.class);
        String type = (String) msg.get("type");

        if ("operation".equals(type)) {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) msg.get("data");
            Map<String, String> info = sessionInfo.get(session);

            DocOperation op = new DocOperation();
            op.setDocId((String) data.get("docId"));
            op.setUserId(info.get("userId"));
            op.setUserName(info.get("userName"));
            op.setOpType((String) data.get("opType"));
            op.setPosition(data.get("position") != null ? ((Number) data.get("position")).intValue() : null);
            op.setContent((String) data.get("content"));
            op.setDeleteLength(data.get("deleteLength") != null ? ((Number) data.get("deleteLength")).intValue() : 0);
            docService.recordOperation(op);

            // 广播给同房间的所有客户端
            Map<String, Object> broadcast = new HashMap<>();
            broadcast.put("type", "operation");
            Map<String, Object> broadcastData = new HashMap<>(data);
            broadcastData.put("userId", info.get("userId"));
            broadcastData.put("userName", info.get("userName"));
            broadcastData.put("opId", op.getId());
            broadcast.put("data", broadcastData);

            String json = mapper.writeValueAsString(broadcast);
            for (WebSocketSession s : rooms.getOrDefault(op.getDocId(), Set.of())) {
                if (s.isOpen()) {
                    synchronized (s) {
                        s.sendMessage(new TextMessage(json));
                    }
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Map<String, String> info = sessionInfo.remove(session);
        if (info != null) {
            String docId = info.get("docId");
            Set<WebSocketSession> room = rooms.get(docId);
            if (room != null) {
                room.remove(session);
                if (room.isEmpty()) rooms.remove(docId);
            }
            broadcastUsers(docId);
            log.info("用户 {} 离开文档 {}", info.get("userName"), docId);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket 错误", exception);
    }

    private void broadcastUsers(String docId) {
        Set<WebSocketSession> room = rooms.get(docId);
        List<Map<String, String>> users = new ArrayList<>();
        if (room != null) {
            for (WebSocketSession s : room) {
                Map<String, String> info = sessionInfo.get(s);
                if (info != null) {
                    users.add(Map.of("userId", info.get("userId"), "userName", info.get("userName")));
                }
            }
        }
        try {
            String json = mapper.writeValueAsString(Map.of("type", "users", "data", users));
            if (room != null) {
                for (WebSocketSession s : room) {
                    if (s.isOpen()) {
                        synchronized (s) {
                            s.sendMessage(new TextMessage(json));
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.error("广播在线用户失败", e);
        }
    }

    private String extractDocId(WebSocketSession session) {
        String path = session.getUri().getPath();
        // /ws/doc/{docId}
        String[] parts = path.split("/");
        return parts[parts.length - 1];
    }

    private String extractToken(WebSocketSession session) {
        String query = session.getUri().getQuery();
        if (query != null) {
            for (String param : query.split("&")) {
                if (param.startsWith("token=")) {
                    return param.substring(6);
                }
            }
        }
        return null;
    }
}

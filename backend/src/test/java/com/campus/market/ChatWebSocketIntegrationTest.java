package com.campus.market;

import com.campus.market.dto.ChatHistoryQuery;
import com.campus.market.dto.UserLoginRequest;
import com.campus.market.dto.UserRegisterRequest;
import com.campus.market.mapper.MessageMapper;
import com.campus.market.service.ChatMessageService;
import com.campus.market.service.UserService;
import com.campus.market.vo.ChatMessageVO;
import com.campus.market.vo.LoginVO;
import com.campus.market.vo.UserVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Starts a real server and verifies two authenticated users exchange persisted messages.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ChatWebSocketIntegrationTest {

    @LocalServerPort
    private int port;
    @Autowired
    private UserService userService;
    @Autowired
    private ChatMessageService chatMessageService;
    @Autowired
    private MessageMapper messageMapper;
    @Autowired
    private SimpUserRegistry simpUserRegistry;

    private final WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());

    @AfterEach
    void stopClient() {
        stompClient.stop();
    }

    @Test
    void shouldExchangeAndPersistMessagesBetweenTwoUsers() throws Exception {
        MappingJackson2MessageConverter messageConverter = new MappingJackson2MessageConverter();
        messageConverter.setObjectMapper(new ObjectMapper().findAndRegisterModules());
        stompClient.setMessageConverter(messageConverter);
        stompClient.setDefaultHeartbeat(new long[]{0, 0});
        stompClient.start();

        Account alice = registerAndLogin("chat_alice", "chat-alice@example.com");
        Account bob = registerAndLogin("chat_bob", "chat-bob@example.com");
        StompSession aliceSession = connect(alice.token());
        StompSession bobSession = connect(bob.token());

        BlockingQueue<ChatMessageVO> aliceMessages = subscribe(aliceSession);
        BlockingQueue<ChatMessageVO> bobMessages = subscribe(bobSession);
        awaitSubscription("chat_alice");
        awaitSubscription("chat_bob");

        aliceSession.send("/app/chat.send", Map.of(
                "receiverId", bob.user().id(),
                "content", "你好，我想咨询这件商品"
        ));
        ChatMessageVO bobReceived = bobMessages.poll(5, TimeUnit.SECONDS);
        assertThat(bobReceived).isNotNull();
        assertThat(bobReceived.content()).isEqualTo("你好，我想咨询这件商品");
        assertThat(bobReceived.senderId()).isEqualTo(alice.user().id());

        bobSession.send("/app/chat.send", Map.of(
                "receiverId", alice.user().id(),
                "content", "你好，可以当面查看"
        ));
        ChatMessageVO aliceReceived = aliceMessages.poll(5, TimeUnit.SECONDS);
        assertThat(aliceReceived).isNotNull();
        assertThat(aliceReceived.content()).isEqualTo("你好，可以当面查看");
        assertThat(aliceReceived.senderId()).isEqualTo(bob.user().id());

        assertThat(messageMapper.selectCount(null)).isEqualTo(2);
        ChatHistoryQuery historyQuery = new ChatHistoryQuery();
        assertThat(chatMessageService.history(Long.valueOf(alice.user().id()),
                Long.valueOf(bob.user().id()), historyQuery).records())
                .extracting(ChatMessageVO::content)
                .containsExactly("你好，我想咨询这件商品", "你好，可以当面查看");

        aliceSession.disconnect();
        bobSession.disconnect();
    }

    @Test
    void shouldRejectRefreshTokenDuringWebSocketConnect() {
        stompClient.start();
        Account account = registerAndLogin("chat_refresh", "chat-refresh@example.com");

        assertThatThrownBy(() -> connect(account.refreshToken()))
                .isInstanceOf(Exception.class);
    }

    private BlockingQueue<ChatMessageVO> subscribe(StompSession session) {
        BlockingQueue<ChatMessageVO> messages = new LinkedBlockingQueue<>();
        session.subscribe("/user/queue/messages", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessageVO.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                messages.add((ChatMessageVO) payload);
            }
        });
        return messages;
    }

    private void awaitSubscription(String username) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            var user = simpUserRegistry.getUser(username);
            boolean subscribed = user != null && user.getSessions().stream()
                    .flatMap(session -> session.getSubscriptions().stream())
                    .anyMatch(subscription -> "/user/queue/messages".equals(subscription.getDestination()));
            if (subscribed) {
                return;
            }
            TimeUnit.MILLISECONDS.sleep(20);
        }
        throw new IllegalStateException("User subscription was not registered: " + username);
    }

    private StompSession connect(String token) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        return stompClient.connectAsync(
                        "ws://localhost:" + port + "/api/ws",
                        new WebSocketHttpHeaders(),
                        connectHeaders,
                        new StompSessionHandlerAdapter() {
                        })
                .get(10, TimeUnit.SECONDS);
    }

    private Account registerAndLogin(String username, String email) {
        UserVO user = userService.register(new UserRegisterRequest(
                username, "Campus@123", username, "示例大学", email));
        LoginVO login = userService.login(new UserLoginRequest(username, "Campus@123"));
        return new Account(user, login.token(), login.refreshToken());
    }

    private record Account(UserVO user, String token, String refreshToken) {
    }
}

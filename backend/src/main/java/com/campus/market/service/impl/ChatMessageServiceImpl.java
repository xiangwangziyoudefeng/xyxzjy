package com.campus.market.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.market.common.PageVO;
import com.campus.market.dto.ChatHistoryQuery;
import com.campus.market.dto.ChatMessageRequest;
import com.campus.market.entity.Message;
import com.campus.market.entity.User;
import com.campus.market.exception.BusinessException;
import com.campus.market.mapper.MessageMapper;
import com.campus.market.mapper.UserMapper;
import com.campus.market.service.ChatMessageService;
import com.campus.market.service.OnlineUserRegistry;
import com.campus.market.vo.ChatMessageVO;
import com.campus.market.vo.ChatUserVO;
import com.campus.market.vo.ConversationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores messages transactionally and publishes only after a successful commit.
 */
@Service
@RequiredArgsConstructor
public class ChatMessageServiceImpl implements ChatMessageService {

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final OnlineUserRegistry onlineUserRegistry;

    @Override
    @Transactional
    public ChatMessageVO send(Long senderId, ChatMessageRequest request) {
        if (senderId.equals(request.receiverId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能给自己发送消息");
        }
        requireEnabledUser(senderId);
        User receiver = requireEnabledUser(request.receiverId());

        Message message = new Message();
        message.setSenderId(senderId);
        message.setReceiverId(request.receiverId());
        message.setContent(request.content().trim());
        messageMapper.insert(message);
        ChatMessageVO result = toVO(message);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                messagingTemplate.convertAndSendToUser(receiver.getUsername(), "/queue/messages", result);
            }
        });
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PageVO<ChatMessageVO> history(Long currentUserId, Long otherUserId, ChatHistoryQuery query) {
        requireDistinctContact(currentUserId, otherUserId);
        requireEnabledUser(otherUserId);
        var wrapper = Wrappers.<Message>lambdaQuery()
                .and(conversation -> conversation
                        .nested(sent -> sent
                                .eq(Message::getSenderId, currentUserId)
                                .eq(Message::getReceiverId, otherUserId))
                        .or(received -> received
                                .eq(Message::getSenderId, otherUserId)
                                .eq(Message::getReceiverId, currentUserId)))
                .orderByDesc(Message::getCreateTime, Message::getId);
        IPage<Message> result = messageMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Message> chronological = new ArrayList<>(result.getRecords());
        Collections.reverse(chronological);
        return PageVO.of(chronological.stream().map(this::toVO).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationVO> conversations(Long currentUserId) {
        List<Message> latestMessages = messageMapper.selectLatestConversations(currentUserId);
        if (latestMessages.isEmpty()) {
            return List.of();
        }
        List<Long> contactIds = latestMessages.stream()
                .map(message -> currentUserId.equals(message.getSenderId())
                        ? message.getReceiverId() : message.getSenderId())
                .distinct()
                .toList();
        Map<Long, User> contacts = loadUsers(contactIds);
        return latestMessages.stream().map(message -> {
            Long contactId = currentUserId.equals(message.getSenderId())
                    ? message.getReceiverId() : message.getSenderId();
            User contact = contacts.get(contactId);
            if (contact == null) {
                throw new BusinessException(HttpStatus.NOT_FOUND, "会话用户不存在");
            }
            return new ConversationVO(toChatUser(contact), toVO(message));
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ChatUserVO contact(Long currentUserId, Long contactUserId) {
        requireDistinctContact(currentUserId, contactUserId);
        return toChatUser(requireEnabledUser(contactUserId));
    }

    private void requireDistinctContact(Long currentUserId, Long contactUserId) {
        if (currentUserId.equals(contactUserId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能与自己建立会话");
        }
    }

    private User requireEnabledUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在或已停用");
        }
        return user;
    }

    private Map<Long, User> loadUsers(List<Long> userIds) {
        Map<Long, User> users = new HashMap<>();
        userMapper.selectByIds(userIds).forEach(user -> users.put(user.getId(), user));
        return users;
    }

    private ChatUserVO toChatUser(User user) {
        return new ChatUserVO(String.valueOf(user.getId()), user.getNickname(), user.getSchool(),
                onlineUserRegistry.isOnline(user.getUsername()));
    }

    private ChatMessageVO toVO(Message message) {
        return new ChatMessageVO(String.valueOf(message.getId()), String.valueOf(message.getSenderId()),
                String.valueOf(message.getReceiverId()), message.getContent(), message.getCreateTime());
    }
}

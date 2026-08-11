package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.entity.Message;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * MyBatis mapper for messages and latest-conversation projection.
 */
public interface MessageMapper extends BaseMapper<Message> {

    @Select("""
            SELECT m.*
            FROM `message` m
            INNER JOIN (
                SELECT counterpart_id, MAX(id) AS max_id
                FROM (
                    SELECT id,
                           CASE WHEN sender_id = #{userId} THEN receiver_id ELSE sender_id END AS counterpart_id
                    FROM `message`
                    WHERE sender_id = #{userId} OR receiver_id = #{userId}
                ) message_participants
                GROUP BY counterpart_id
            ) latest ON latest.max_id = m.id
            ORDER BY m.create_time DESC, m.id DESC
            """)
    List<Message> selectLatestConversations(@Param("userId") Long userId);
}


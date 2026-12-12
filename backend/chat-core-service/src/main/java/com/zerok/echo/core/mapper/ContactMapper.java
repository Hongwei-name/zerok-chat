package com.zerok.echo.core.mapper;

import com.zerok.echo.core.domain.vo.ContactVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface ContactMapper {
    @Select("""
            SELECT CAST(contact.user_id AS CHAR) AS userId,
                   contact.nickname AS nickname,
                   contact.avatar_url AS avatarUrl
            FROM friendships friendship
            INNER JOIN users contact
                ON contact.user_id = CASE
                    WHEN friendship.user_low_id = #{userId} THEN friendship.user_high_id
                    ELSE friendship.user_low_id
                END
            WHERE (friendship.user_low_id = #{userId} OR friendship.user_high_id = #{userId})
                AND friendship.status = #{acceptedStatus}
                AND contact.status = #{activeStatus}
            ORDER BY contact.nickname ASC, contact.user_id ASC
            """)
    List<ContactVO> listAcceptedContacts(@Param("userId") Long userId,
            @Param("acceptedStatus") String acceptedStatus,
            @Param("activeStatus") String activeStatus);
}

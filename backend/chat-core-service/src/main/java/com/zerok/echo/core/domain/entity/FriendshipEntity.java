package com.zerok.echo.core.domain.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.enums.FriendshipStatus;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@TableName("friendships")
public class FriendshipEntity implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 较小的用户ID
     * 使用 INPUT 策略，因为我们是在插入前手动用 Math.min() 计算好的，不由数据库生成
     */
    @TableId(type = IdType.INPUT)
    private Long userLowId;

    private Long userHighId;

    //关系状态(PENDING/ACCEPTED/REJECTED等)
    private FriendshipStatus status;

    //发起申请的用户ID
    private Long requestedBy;

    //拉黑发起方用户ID(为空代表未拉黑)
    private Long blockedByUserId;

    private String lowRemark;

    private String highRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}

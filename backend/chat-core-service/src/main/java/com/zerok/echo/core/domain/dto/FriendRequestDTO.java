package com.zerok.echo.core.domain.dto;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class FriendRequestDTO {
    @NotNull(message = "目标用户ID不能为空")
    private Long targetUserId;//被申请方的用户 ID
}

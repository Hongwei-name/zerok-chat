package com.zerok.echo.core.mapper;



import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zerok.echo.core.domain.entity.FriendshipEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface FriendshipMapper extends BaseMapper <FriendshipEntity> {
    /**
     * 根据两个用户ID的较小值和较大值查询关系记录
     * 用于判断两人之间是否已有申请记录或已是好友
     */
    @Select("SELECT * FROM friendships WHERE user_low_id = #{lowId} AND user_high_id = #{highId}")
    FriendshipEntity selectByLowHigh(@Param("lowId") Long lowId, @Param("highId") Long highId);

    /**
     * 更新关系状态（例如：从 PENDING 改为 ACCEPTED）
     * 因为联合主键，MyBatis-Plus 的 updateById 无法使用，必须手写
     */
    @Update("UPDATE friendships SET status = #{status}, updated_at = CURRENT_TIMESTAMP(3) " +
            "WHERE user_low_id = #{lowId} AND user_high_id = #{highId}")
    int updateStatusByLowHigh(@Param("lowId") Long lowId,
            @Param("highId") Long highId,
            @Param("status") String status);

    /**
     * 更新反向申请（当 A 向 B 申请，B 又向 A 申请时，直接升级为好友）
     */
    @Update("UPDATE friendships SET status = #{acceptedStatus}, updated_at = CURRENT_TIMESTAMP(3) " +
            "WHERE user_low_id = #{lowId} AND user_high_id = #{highId} AND status = #{pendingStatus}")
    int acceptReverseRequest(@Param("lowId") Long lowId,
            @Param("highId") Long highId,
            @Param("acceptedStatus") String acceptedStatus,
            @Param("pendingStatus") String pendingStatus);
}

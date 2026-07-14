package com.lightmall.user.service;

/**
 * 积分服务
 */
public interface PointsService {

    /**
     * 增加积分(正数增加,负数扣减),事务内更新 user.points 并写入 points_log
     *
     * @param userId     用户 ID
     * @param amount     变动数量
     * @param changeType 变动类型: 1-下单, 2-评价, 3-签到, 4-退款, 5-管理员调整
     * @param bizId      业务 ID
     * @param remark     备注
     */
    void addPoints(Long userId, int amount, int changeType, String bizId, String remark);

    /**
     * 每日签到(防重)
     *
     * @return true=签到成功 false=今日已签到
     */
    boolean checkAndSign(Long userId);
}

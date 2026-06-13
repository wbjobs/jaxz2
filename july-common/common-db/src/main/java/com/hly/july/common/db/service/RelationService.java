package com.hly.july.common.db.service;

import com.hly.july.common.db.entity.Relation;
import com.hly.july.common.core.result.ResultCode;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-07-18
 */
public interface RelationService extends IService<Relation> {

    /**
     * 关注用户
     *
     * @param userId   当前用户ID
     * @param peerId   目标用户ID
     * @param peerType 目标类型 (person/group)
     * @return ResultCode 业务状态码
     */
    ResultCode followUser(String userId, String peerId, String peerType);

    /**
     * 取关用户
     *
     * @param userId   当前用户ID
     * @param peerId   目标用户ID
     * @param peerType 目标类型
     * @return ResultCode 业务状态码
     */
    ResultCode unfollowUser(String userId, String peerId, String peerType);

    /**
     * 拉黑用户
     *
     * @param userId   当前用户ID
     * @param peerId   目标用户ID
     * @param peerType 目标类型
     * @return ResultCode 业务状态码
     */
    ResultCode blockUser(String userId, String peerId, String peerType);

    /**
     * 查询好友列表
     *
     * @param userId 用户ID
     * @return 好友关系列表
     */
    List<Relation> getFriendList(String userId);

    /**
     * 查询黑名单列表
     *
     * @param userId 用户ID
     * @return 黑名单关系列表
     */
    List<Relation> getBlackList(String userId);
}

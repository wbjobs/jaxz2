package com.hly.july.common.db.service;

import com.hly.july.common.core.exception.ServiceInternalException;
import com.hly.july.common.db.entity.Relation;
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
     * 关注用户：在 userId 与 peerId 之间建立/更新好友关系(rel_type=FRIEND, peer_type=PERSON)。
     *
     * @param userId 发起方用户id
     * @param peerId 被关注方用户id
     * @return 是否成功
     */
    Boolean followUser(String userId, String peerId) throws ServiceInternalException;

    /**
     * 取消关注：删除 userId 对 peerId 的好友关系(rel_type=FRIEND, peer_type=PERSON)。
     *
     * @param userId 发起方用户id
     * @param peerId 被取关方用户id
     * @return 是否成功
     */
    Boolean unfollowUser(String userId, String peerId) throws ServiceInternalException;

    /**
     * 拉黑用户：将 userId 对 peerId 的关系标记为黑名单(rel_type=BLACK, peer_type=PERSON)。
     *
     * @param userId 发起方用户id
     * @param peerId 被拉黑方用户id
     * @return 是否成功
     */
    Boolean blockUser(String userId, String peerId) throws ServiceInternalException;

    /**
     * 查询好友列表：返回 userId 的全部好友关系(rel_type=FRIEND, peer_type=PERSON)。
     *
     * @param userId 用户id
     * @return 好友关系列表
     */
    List<Relation> getFriendList(String userId) throws ServiceInternalException;

    /**
     * 查询黑名单列表：返回 userId 的全部黑名单关系(rel_type=BLACK, peer_type=PERSON)。
     *
     * @param userId 用户id
     * @return 黑名单关系列表
     */
    List<Relation> getBlackList(String userId) throws ServiceInternalException;

}

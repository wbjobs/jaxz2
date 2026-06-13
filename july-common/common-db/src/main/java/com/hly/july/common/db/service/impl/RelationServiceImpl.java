package com.hly.july.common.db.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hly.july.common.core.constant.ContainerEnum;
import com.hly.july.common.core.constant.RelationTypeEnum;
import com.hly.july.common.core.result.ResultCode;
import com.hly.july.common.core.util.DateUtils;
import com.hly.july.common.db.entity.Relation;
import com.hly.july.common.db.mapper.RelationMapper;
import com.hly.july.common.db.service.RelationService;
import com.hly.july.common.db.utils.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 关系服务实现类，提供关注、取关、拉黑、好友列表、黑名单列表功能
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-07-18
 */
@Slf4j
@Service
public class RelationServiceImpl extends ServiceImpl<RelationMapper, Relation> implements RelationService {

    @Resource
    private RedisUtils redisUtils;

    private static final String USER_RELATION_FILTER = "user_relation_filter_";

    /**
     * 关注用户
     * 在数据库中创建一条 rel_type=FOLLOW 的关系记录
     *
     * @param userId   当前用户ID
     * @param peerId   目标用户ID
     * @param peerType 目标类型 (person/group)
     * @return ResultCode 业务状态码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCode followUser(String userId, String peerId, String peerType) {
        log.info("followUser userId:{}, peerId:{}, peerType:{}", userId, peerId, peerType);
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(peerId)) {
            log.warn("followUser param invalid, userId:{}, peerId:{}", userId, peerId);
            return ResultCode.API_VALIDATION_ERROR;
        }
        if (userId.equals(peerId)) {
            log.warn("followUser can not follow self, userId:{}", userId);
            return ResultCode.USER_SOCIAL_CAN_NOT_FOLLOW_SELF;
        }
        try {
            // 检查是否已经关注
            QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .eq("peer_id", peerId)
                    .eq("rel_type", RelationTypeEnum.FOLLOW.getCode());
            if (StringUtils.isNotEmpty(peerType)) {
                queryWrapper.eq("peer_type", peerType);
            }
            List<Relation> existList = baseMapper.selectList(queryWrapper);
            if (CollectionUtils.isNotEmpty(existList)) {
                log.warn("followUser already following, userId:{}, peerId:{}", userId, peerId);
                return ResultCode.USER_SOCIAL_ALREADY_FOLLOWING;
            }

            // 创建关注关系
            Relation relation = new Relation();
            relation.setRelId(IdWorker.getIdStr());
            relation.setUserId(userId);
            relation.setPeerId(peerId);
            relation.setPeerType(StringUtils.isNotEmpty(peerType) ? peerType : String.valueOf(ContainerEnum.PERSON.getCode()));
            relation.setRelType(RelationTypeEnum.FOLLOW.getCode());
            relation.setGmtCreate(DateUtils.getCurrentDateTime());
            save(relation);
            log.info("followUser success, userId:{}, peerId:{}", userId, peerId);
            return ResultCode.SUCCESS;
        } catch (Exception e) {
            log.error("followUser error, userId:{}, peerId:{}", userId, peerId, e);
            return ResultCode.API_DB_FAIL;
        }
    }

    /**
     * 取关用户
     * 删除数据库中 rel_type=FOLLOW 的关系记录
     *
     * @param userId   当前用户ID
     * @param peerId   目标用户ID
     * @param peerType 目标类型
     * @return ResultCode 业务状态码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCode unfollowUser(String userId, String peerId, String peerType) {
        log.info("unfollowUser userId:{}, peerId:{}, peerType:{}", userId, peerId, peerType);
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(peerId)) {
            log.warn("unfollowUser param invalid, userId:{}, peerId:{}", userId, peerId);
            return ResultCode.API_VALIDATION_ERROR;
        }
        try {
            QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .eq("peer_id", peerId)
                    .eq("rel_type", RelationTypeEnum.FOLLOW.getCode());
            if (StringUtils.isNotEmpty(peerType)) {
                queryWrapper.eq("peer_type", peerType);
            }
            List<Relation> existList = baseMapper.selectList(queryWrapper);
            if (CollectionUtils.isEmpty(existList)) {
                log.warn("unfollowUser not following, userId:{}, peerId:{}", userId, peerId);
                return ResultCode.USER_SOCIAL_NOT_FOLLOWING;
            }
            remove(queryWrapper);
            log.info("unfollowUser success, userId:{}, peerId:{}", userId, peerId);
            return ResultCode.SUCCESS;
        } catch (Exception e) {
            log.error("unfollowUser error, userId:{}, peerId:{}", userId, peerId, e);
            return ResultCode.API_DB_FAIL;
        }
    }

    /**
     * 拉黑用户
     * 在 Redis filter hash 中记录 BLACK 状态，同时移除已有的 FOLLOW 关系
     *
     * @param userId   当前用户ID
     * @param peerId   目标用户ID
     * @param peerType 目标类型
     * @return ResultCode 业务状态码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultCode blockUser(String userId, String peerId, String peerType) {
        log.info("blockUser userId:{}, peerId:{}, peerType:{}", userId, peerId, peerType);
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(peerId)) {
            log.warn("blockUser param invalid, userId:{}, peerId:{}", userId, peerId);
            return ResultCode.API_VALIDATION_ERROR;
        }
        if (userId.equals(peerId)) {
            log.warn("blockUser can not block self, userId:{}", userId);
            return ResultCode.API_VALIDATION_ERROR;
        }
        try {
            // 检查是否已经拉黑
            if (redisUtils.hHasKey(USER_RELATION_FILTER + userId, peerId)) {
                Integer existCode = (Integer) redisUtils.hGet(USER_RELATION_FILTER + userId, peerId);
                if (RelationTypeEnum.BLACK.getCode().equals(existCode)) {
                    log.warn("blockUser already blocked, userId:{}, peerId:{}", userId, peerId);
                    return ResultCode.USER_SOCIAL_BE_BLACKED;
                }
            }

            // 在 Redis 中设置拉黑状态
            redisUtils.hSet(USER_RELATION_FILTER + userId, peerId, RelationTypeEnum.BLACK.getCode());

            // 移除已有的关注关系
            QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .eq("peer_id", peerId)
                    .eq("rel_type", RelationTypeEnum.FOLLOW.getCode());
            if (StringUtils.isNotEmpty(peerType)) {
                queryWrapper.eq("peer_type", peerType);
            }
            baseMapper.delete(queryWrapper);

            log.info("blockUser success, userId:{}, peerId:{}", userId, peerId);
            return ResultCode.SUCCESS;
        } catch (Exception e) {
            log.error("blockUser error, userId:{}, peerId:{}", userId, peerId, e);
            return ResultCode.API_DB_FAIL;
        }
    }

    /**
     * 查询好友列表
     * 从数据库中查询 rel_type=FRIEND 且 peer_type=PERSON 的关系记录
     *
     * @param userId 用户ID
     * @return 好友关系列表
     */
    @Override
    public List<Relation> getFriendList(String userId) {
        log.info("getFriendList userId:{}", userId);
        if (StringUtils.isEmpty(userId)) {
            log.warn("getFriendList param invalid, userId is empty");
            return new ArrayList<>();
        }
        try {
            QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .eq("rel_type", RelationTypeEnum.FRIEND.getCode())
                    .eq("peer_type", String.valueOf(ContainerEnum.PERSON.getCode()))
                    .orderByDesc("gmt_create");
            List<Relation> friendList = baseMapper.selectList(queryWrapper);
            log.info("getFriendList userId:{}, size:{}", userId, friendList.size());
            return friendList;
        } catch (Exception e) {
            log.error("getFriendList error, userId:{}", userId, e);
            return new ArrayList<>();
        }
    }

    /**
     * 查询黑名单列表
     * 从 Redis filter hash 中获取所有被拉黑的 peerId，同时查询数据库中 rel_type=BLACK 的记录
     *
     * @param userId 用户ID
     * @return 黑名单关系列表
     */
    @Override
    public List<Relation> getBlackList(String userId) {
        log.info("getBlackList userId:{}", userId);
        if (StringUtils.isEmpty(userId)) {
            log.warn("getBlackList param invalid, userId is empty");
            return new ArrayList<>();
        }
        try {
            List<Relation> blackList = new ArrayList<>();

            // 从 Redis filter hash 中获取所有拉黑记录
            Map<Object, Object> filterMap = redisUtils.hmGet(USER_RELATION_FILTER + userId);
            if (filterMap != null && !filterMap.isEmpty()) {
                for (Map.Entry<Object, Object> entry : filterMap.entrySet()) {
                    String peerId = (String) entry.getKey();
                    Integer relTypeCode = (Integer) entry.getValue();
                    if (RelationTypeEnum.BLACK.getCode().equals(relTypeCode)) {
                        Relation relation = new Relation();
                        relation.setUserId(userId);
                        relation.setPeerId(peerId);
                        relation.setRelType(RelationTypeEnum.BLACK.getCode());
                        blackList.add(relation);
                    }
                }
            }

            // 从数据库中查询 rel_type=BLACK 的记录（兼容）
            QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_id", userId)
                    .eq("rel_type", RelationTypeEnum.BLACK.getCode())
                    .orderByDesc("gmt_create");
            List<Relation> dbBlackList = baseMapper.selectList(queryWrapper);
            if (CollectionUtils.isNotEmpty(dbBlackList)) {
                for (Relation dbRelation : dbBlackList) {
                    boolean alreadyInList = false;
                    for (Relation existing : blackList) {
                        if (existing.getPeerId() != null && existing.getPeerId().equals(dbRelation.getPeerId())) {
                            alreadyInList = true;
                            break;
                        }
                    }
                    if (!alreadyInList) {
                        blackList.add(dbRelation);
                    }
                }
            }

            log.info("getBlackList userId:{}, size:{}", userId, blackList.size());
            return blackList;
        } catch (Exception e) {
            log.error("getBlackList error, userId:{}", userId, e);
            return new ArrayList<>();
        }
    }
}

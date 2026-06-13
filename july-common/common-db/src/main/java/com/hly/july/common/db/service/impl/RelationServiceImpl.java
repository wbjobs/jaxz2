package com.hly.july.common.db.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hly.july.common.core.constant.ContainerEnum;
import com.hly.july.common.core.constant.RelationTypeEnum;
import com.hly.july.common.core.exception.ServiceInternalException;
import com.hly.july.common.core.result.ResultCode;
import com.hly.july.common.db.entity.Relation;
import com.hly.july.common.db.mapper.RelationMapper;
import com.hly.july.common.db.service.RelationService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * @ClassName RelationServiceImpl
 * @Description 通过 rel_type 与 peer_type 区分关系类型，提供关注、取关、拉黑及好友/黑名单查询能力
 * @Author Linyuan Hou
 * @Date 2021/7/18
 * @Version 1.0.0
 **/
@Slf4j
@Service
public class RelationServiceImpl extends ServiceImpl<RelationMapper, Relation> implements RelationService {

    /**
     * 用户间关系的 peer_type，使用 ContainerEnum.PERSON 的编码字符串形式
     */
    private static final String PERSON_PEER_TYPE = String.valueOf(ContainerEnum.PERSON.getCode());

    @Override
    public Boolean followUser(String userId, String peerId) throws ServiceInternalException {
        log.info("followUser userId:{},peerId:{}", userId, peerId);
        return upInsertPersonRelation(userId, peerId, RelationTypeEnum.FRIEND.getCode());
    }

    @Override
    public Boolean unfollowUser(String userId, String peerId) throws ServiceInternalException {
        log.info("unfollowUser userId:{},peerId:{}", userId, peerId);
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(peerId)) {
            log.warn("unfollowUser param invalid, userId:{},peerId:{}", userId, peerId);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId).eq("peer_id", peerId)
                .eq("peer_type", PERSON_PEER_TYPE).eq("rel_type", RelationTypeEnum.FRIEND.getCode());
        return super.remove(queryWrapper);
    }

    @Override
    public Boolean blockUser(String userId, String peerId) throws ServiceInternalException {
        log.info("blockUser userId:{},peerId:{}", userId, peerId);
        return upInsertPersonRelation(userId, peerId, RelationTypeEnum.BLACK.getCode());
    }

    @Override
    public List<Relation> getFriendList(String userId) throws ServiceInternalException {
        log.info("getFriendList userId:{}", userId);
        return listPersonRelationByRelType(userId, RelationTypeEnum.FRIEND.getCode());
    }

    @Override
    public List<Relation> getBlackList(String userId) throws ServiceInternalException {
        log.info("getBlackList userId:{}", userId);
        return listPersonRelationByRelType(userId, RelationTypeEnum.BLACK.getCode());
    }

    /**
     * 以 user_id + peer_id + peer_type(PERSON) 为唯一维度，存在则更新 rel_type，否则插入新关系。
     */
    private Boolean upInsertPersonRelation(String userId, String peerId, Integer relType) throws ServiceInternalException {
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(peerId)) {
            log.warn("upInsertPersonRelation param invalid, userId:{},peerId:{}", userId, peerId);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        if (userId.equals(peerId)) {
            log.warn("upInsertPersonRelation can not relate to self, userId:{}", userId);
            throw new ServiceInternalException(ResultCode.API_INVALID);
        }
        QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId).eq("peer_id", peerId).eq("peer_type", PERSON_PEER_TYPE);
        List<Relation> relationList = baseMapper.selectList(queryWrapper);
        if (relationList.size() > 1) {
            log.warn("upInsertPersonRelation duplicate data, userId:{},peerId:{}", userId, peerId);
            throw new ServiceInternalException(ResultCode.API_DUPLICATE_DATA);
        } else if (relationList.size() == 1) {
            UpdateWrapper<Relation> updateWrapper = new UpdateWrapper<>();
            updateWrapper.set("rel_type", relType)
                    .eq("user_id", userId).eq("peer_id", peerId).eq("peer_type", PERSON_PEER_TYPE);
            return super.update(updateWrapper);
        } else {
            Relation relation = new Relation();
            relation.setRelId(String.valueOf(IdWorker.getId()));
            relation.setUserId(userId);
            relation.setPeerId(peerId);
            relation.setPeerType(PERSON_PEER_TYPE);
            relation.setRelType(relType);
            relation.setGmtCreate(new Date());
            return super.save(relation);
        }
    }

    /**
     * 按 rel_type 查询某用户的人物关系列表(peer_type=PERSON)。
     */
    private List<Relation> listPersonRelationByRelType(String userId, Integer relType) throws ServiceInternalException {
        if (StringUtils.isEmpty(userId)) {
            log.warn("listPersonRelationByRelType param invalid, userId is null");
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        QueryWrapper<Relation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId).eq("peer_type", PERSON_PEER_TYPE).eq("rel_type", relType);
        return baseMapper.selectList(queryWrapper);
    }
}

package com.hly.july.common.db.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hly.july.common.core.constant.UserStatusEnum;
import com.hly.july.common.core.exception.ServiceInternalException;
import com.hly.july.common.core.result.ResultCode;
import com.hly.july.common.db.entity.User;
import com.hly.july.common.db.mapper.UserMapper;
import com.hly.july.common.db.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * @ClassName UserServiceImpl
 * @Description 用户服务实现类，提供多条件组合分页查询与批量状态更新
 * @Author Linyuan Hou
 * @Date 2026/6/13
 * @Version 1.0.0
 **/
@Slf4j
@Service("commonDbUserServiceImpl")
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Override
    public IPage<User> pageUserByConditions(Integer pageNum, Integer pageSize,
                                            String userName, String email, Integer status,
                                            Date gmtCreateStart, Date gmtCreateEnd) throws ServiceInternalException {
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1) {
            log.warn("pageUserByConditions invalid page params, pageNum:{}, pageSize:{}", pageNum, pageSize);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        if (status != null && !UserStatusEnum.getAllUserStatusCodeList().contains(status)) {
            log.warn("pageUserByConditions invalid status:{}", status);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        if (gmtCreateStart != null && gmtCreateEnd != null && gmtCreateStart.after(gmtCreateEnd)) {
            log.warn("pageUserByConditions invalid time range, start:{}, end:{}", gmtCreateStart, gmtCreateEnd);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(StringUtils.isNotBlank(userName), "user_name", userName)
                .eq(StringUtils.isNotBlank(email), "email", email)
                .eq(status != null, "status", status)
                .ge(gmtCreateStart != null, "gmt_create", gmtCreateStart)
                .le(gmtCreateEnd != null, "gmt_create", gmtCreateEnd)
                .orderByDesc("gmt_create");
        Page<User> page = new Page<>(pageNum, pageSize);
        return baseMapper.selectPage(page, queryWrapper);
    }

    @Override
    public Boolean batchUpdateUserStatus(List<String> userIds, Integer status) throws ServiceInternalException {
        if (CollectionUtils.isEmpty(userIds) || status == null
                || !UserStatusEnum.getAllUserStatusCodeList().contains(status)) {
            log.warn("batchUpdateUserStatus invalid params, userIds:{}, status:{}", userIds, status);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR);
        }
        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("status", status).in("user_id", userIds);
        return super.update(updateWrapper);
    }

}

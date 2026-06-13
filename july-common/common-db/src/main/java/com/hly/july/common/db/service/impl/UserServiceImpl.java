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
 * <p>
 *  用户服务实现类
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-07-18
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    @Override
    public IPage<User> queryUserPage(Page<User> page,
                                     String userName,
                                     String email,
                                     Integer status,
                                     Date startTime,
                                     Date endTime) throws ServiceInternalException {
        if (page == null) {
            log.warn("queryUserPage page param is null");
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR, "分页参数不能为空");
        }

        // 校验状态值合法性
        if (status != null && UserStatusEnum.getEnumByCode(status) == null) {
            log.warn("queryUserPage invalid status: {}", status);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR, "无效的用户状态");
        }

        // 校验时间范围合法性
        if (startTime != null && endTime != null && startTime.after(endTime)) {
            log.warn("queryUserPage startTime after endTime, startTime: {}, endTime: {}", startTime, endTime);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR, "起始时间不能晚于截止时间");
        }

        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(StringUtils.isNotBlank(userName), "user_name", userName)
                .like(StringUtils.isNotBlank(email), "email", email)
                .eq(status != null, "status", status)
                .ge(startTime != null, "gmt_create", startTime)
                .le(endTime != null, "gmt_create", endTime)
                .orderByDesc("gmt_create");

        return baseMapper.selectPage(page, queryWrapper);
    }

    @Override
    public Boolean batchUpdateUserStatus(List<String> userIds, Integer targetStatus) throws ServiceInternalException {
        if (CollectionUtils.isEmpty(userIds)) {
            log.warn("batchUpdateUserStatus userIds is empty");
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR, "用户ID列表不能为空");
        }

        if (targetStatus == null || UserStatusEnum.getEnumByCode(targetStatus) == null) {
            log.warn("batchUpdateUserStatus invalid targetStatus: {}", targetStatus);
            throw new ServiceInternalException(ResultCode.API_VALIDATION_ERROR, "无效的目标状态");
        }

        User updateUser = new User();
        updateUser.setStatus(targetStatus);
        updateUser.setGmtUpdate(new Date());

        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.in("user_id", userIds);

        boolean result = update(updateUser, updateWrapper);
        if (!result) {
            log.warn("batchUpdateUserStatus update failed, userIds: {}, targetStatus: {}", userIds, targetStatus);
            throw new ServiceInternalException(ResultCode.API_DB_FAIL, "批量更新用户状态失败");
        }

        log.info("batchUpdateUserStatus success, updated {} users to status {}", userIds.size(), targetStatus);
        return true;
    }
}

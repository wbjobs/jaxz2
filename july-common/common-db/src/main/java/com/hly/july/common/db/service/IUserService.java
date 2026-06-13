package com.hly.july.common.db.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hly.july.common.core.exception.ServiceInternalException;
import com.hly.july.common.db.entity.User;

import java.util.Date;
import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-06-12
 */
public interface IUserService extends IService<User> {

    /**
     * 多条件组合分页查询用户
     *
     * @param page      分页参数
     * @param userName  用户名(模糊匹配, 可为空)
     * @param email     邮箱(模糊匹配, 可为空)
     * @param status    用户状态(可为空)
     * @param startTime 注册时间起始(可为空)
     * @param endTime   注册时间截止(可为空)
     * @return 分页结果
     * @throws ServiceInternalException 参数校验异常
     */
    IPage<User> queryUserPage(Page<User> page,
                              String userName,
                              String email,
                              Integer status,
                              Date startTime,
                              Date endTime) throws ServiceInternalException;

    /**
     * 批量更新用户状态
     *
     * @param userIds   用户ID列表
     * @param targetStatus 目标状态(参考 {@link com.hly.july.common.core.constant.UserStatusEnum})
     * @return 是否全部更新成功
     * @throws ServiceInternalException 参数校验或数据库操作异常
     */
    Boolean batchUpdateUserStatus(List<String> userIds, Integer targetStatus) throws ServiceInternalException;

}

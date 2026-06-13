package com.hly.july.common.db.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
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
     * 多条件组合分页查询用户（用户名模糊匹配、邮箱精确匹配、状态精确匹配、注册时间范围）。
     *
     * @param pageNum        当前页码，从 1 开始
     * @param pageSize       每页条数
     * @param userName       用户名，模糊匹配，可为空
     * @param email          邮箱，精确匹配，可为空
     * @param status         用户状态，可为空
     * @param gmtCreateStart 注册时间起始（含），可为空
     * @param gmtCreateEnd   注册时间结束（含），可为空
     * @return 分页结果
     * @throws ServiceInternalException 参数校验失败时抛出 {@link com.hly.july.common.core.result.ResultCode#API_VALIDATION_ERROR}
     */
    IPage<User> pageUserByConditions(Integer pageNum, Integer pageSize,
                                     String userName, String email, Integer status,
                                     Date gmtCreateStart, Date gmtCreateEnd) throws ServiceInternalException;

    /**
     * 批量更新用户状态。
     *
     * @param userIds 用户 ID 列表，不能为空
     * @param status  目标状态，需为合法的用户状态
     * @return 是否更新成功
     * @throws ServiceInternalException 参数校验失败时抛出 {@link com.hly.july.common.core.result.ResultCode#API_VALIDATION_ERROR}
     */
    Boolean batchUpdateUserStatus(List<String> userIds, Integer status) throws ServiceInternalException;

}

package com.hly.july.common.db.service;

import com.hly.july.common.core.exception.ServiceInternalException;
import com.hly.july.common.core.result.Result;
import com.hly.july.common.db.dto.TreeNode;
import com.hly.july.common.db.entity.Category;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-07-16
 */
public interface ICategoryService extends IService<Category> {

    /**
     * 构建分类树形结构
     * <p>
     * 根据type筛选分类, 利用level字段和Container关系表将扁平数据递归组装为多级树
     * </p>
     *
     * @param type 分类类型 (如: 1=VIDEO), 为null时查询所有类型
     * @return 树形结构列表
     */
    Result<List<TreeNode>> buildCategoryTree(Integer type) throws ServiceInternalException;

    /**
     * 构建全量分类树形结构 (不限类型)
     *
     * @return 树形结构列表
     */
    Result<List<TreeNode>> buildCategoryTree() throws ServiceInternalException;
}

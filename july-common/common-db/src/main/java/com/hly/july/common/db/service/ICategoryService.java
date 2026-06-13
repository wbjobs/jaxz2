package com.hly.july.common.db.service;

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
     * 基于 category 表的 level 与 type 字段，将扁平分类数据递归组装为多级树。
     *
     * @return 通用结果，data 为按 type 升序排列的分类树根节点列表
     */
    default Result<List<TreeNode>> buildCategoryTree() {
        return Result.success(TreeNode.buildTree(this.list()));
    }

}

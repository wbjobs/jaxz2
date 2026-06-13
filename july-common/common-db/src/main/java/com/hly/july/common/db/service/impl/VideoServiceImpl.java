package com.hly.july.common.db.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hly.july.common.db.dto.VideoFilterVO;
import com.hly.july.common.db.entity.Video;
import com.hly.july.common.db.mapper.VideoMapper;
import com.hly.july.common.db.service.IVideoService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 视频服务实现类 - 基于QueryWrapper的多条件筛选分页查询
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-07-18
 */
@Slf4j
@Service
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements IVideoService {

    @Override
    public IPage<Video> getVideoPageByFilter(VideoFilterVO filterVO) {
        if (filterVO == null) {
            filterVO = new VideoFilterVO();
        }
        Long pageNum = filterVO.getPageNum() != null && filterVO.getPageNum() > 0 ? filterVO.getPageNum() : 1L;
        Long pageSize = filterVO.getPageSize() != null && filterVO.getPageSize() > 0 ? filterVO.getPageSize() : 10L;
        Page<Video> page = new Page<>(pageNum, pageSize);

        QueryWrapper<Video> queryWrapper = buildFilterQueryWrapper(filterVO);
        return baseMapper.selectPage(page, queryWrapper);
    }

    /**
     * 构建多条件筛选QueryWrapper
     * 遵循项目现有风格: 使用原始列名字符串 + 条件布尔守卫
     *
     * @param filterVO 筛选条件
     * @return QueryWrapper
     */
    protected QueryWrapper<Video> buildFilterQueryWrapper(VideoFilterVO filterVO) {
        QueryWrapper<Video> queryWrapper = new QueryWrapper<>();

        // 作者ID精确匹配
        queryWrapper.eq(StringUtils.isNotEmpty(filterVO.getAuthorId()), "author_id", filterVO.getAuthorId());

        // 主分类ID精确匹配
        queryWrapper.eq(StringUtils.isNotEmpty(filterVO.getCategoryMain()), "category_main", filterVO.getCategoryMain());

        // 子分类ID精确匹配
        queryWrapper.eq(StringUtils.isNotEmpty(filterVO.getCategorySub()), "category_sub", filterVO.getCategorySub());

        // 视频状态IN过滤
        queryWrapper.in(CollectionUtils.isNotEmpty(filterVO.getStatusList()), "status", filterVO.getStatusList());

        // 视频类型IN过滤
        queryWrapper.in(CollectionUtils.isNotEmpty(filterVO.getTypeList()), "type", filterVO.getTypeList());

        // 视频时长范围过滤 (video_time_duration)
        queryWrapper.ge(filterVO.getDurationMin() != null, "video_time_duration", filterVO.getDurationMin());
        queryWrapper.le(filterVO.getDurationMax() != null, "video_time_duration", filterVO.getDurationMax());

        // 发布日期范围过滤 (gmt_push)
        queryWrapper.ge(filterVO.getGmtPushStart() != null, "gmt_push", filterVO.getGmtPushStart());
        queryWrapper.le(filterVO.getGmtPushEnd() != null, "gmt_push", filterVO.getGmtPushEnd());

        // 标签过滤 (tags字段为逗号分隔的标签ID字符串，使用FIND_IN_SET匹配)
        applyTagFilters(queryWrapper, filterVO);

        // 动态排序
        if (StringUtils.isNotEmpty(filterVO.getOrderByColumn())) {
            String orderColumn = filterVO.getOrderByColumn().trim();
            if (filterVO.getIsDesc() != null && !filterVO.getIsDesc()) {
                queryWrapper.orderByAsc(orderColumn);
            } else {
                queryWrapper.orderByDesc(orderColumn);
            }
        } else {
            // 默认按发布日期降序
            queryWrapper.orderByDesc("gmt_push");
        }

        return queryWrapper;
    }

    /**
     * 应用标签过滤条件
     * tags字段存储格式为逗号分隔的标签ID, 如 "tagId1,tagId2,tagId3"
     * 使用MySQL FIND_IN_SET函数进行精确匹配，避免LIKE的误匹配问题
     *
     * @param queryWrapper QueryWrapper
     * @param filterVO     筛选条件
     */
    private void applyTagFilters(QueryWrapper<Video> queryWrapper, VideoFilterVO filterVO) {
        if (CollectionUtils.isEmpty(filterVO.getTagIdList())) {
            return;
        }

        if (filterVO.getTagMatchAll() == null || filterVO.getTagMatchAll()) {
            // AND模式: 每个标签都必须存在于tags字段中
            for (String tagId : filterVO.getTagIdList()) {
                if (StringUtils.isNotEmpty(tagId)) {
                    queryWrapper.apply("FIND_IN_SET({0}, tags)", tagId);
                }
            }
        } else {
            // OR模式: 任意一个标签匹配即可
            StringBuilder orCondition = new StringBuilder("(");
            Object[] params = new Object[filterVO.getTagIdList().size()];
            int paramIndex = 0;
            for (int i = 0; i < filterVO.getTagIdList().size(); i++) {
                String tagId = filterVO.getTagIdList().get(i);
                if (StringUtils.isNotEmpty(tagId)) {
                    if (paramIndex > 0) {
                        orCondition.append(" OR ");
                    }
                    orCondition.append("FIND_IN_SET({").append(paramIndex).append("}, tags)");
                    params[paramIndex] = tagId;
                    paramIndex++;
                }
            }
            orCondition.append(")");
            if (paramIndex > 0) {
                Object[] actualParams = new Object[paramIndex];
                System.arraycopy(params, 0, actualParams, 0, paramIndex);
                queryWrapper.apply(orCondition.toString(), actualParams);
            }
        }
    }
}

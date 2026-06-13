package com.hly.july.common.db.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hly.july.common.db.entity.Video;
import com.hly.july.common.db.mapper.VideoMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @ClassName VideoServiceImpl
 * @Description Video 多条件筛选分页查询
 * @Author Linyuan Hou
 * @Date 2021/7/18
 * @Version 1.0.0
 **/
@Slf4j
@Service("dbVideoService")
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements IService<Video> {

    private static final long DEFAULT_CURRENT_PAGE = 1L;
    private static final long DEFAULT_PAGE_LIMIT = 10L;

    /**
     * 按分类(category_main/category_sub)、标签(tags)、作者(author_id)、视频时长区间、发布日期(gmt_push)区间组合过滤分页查询。
     * 所有过滤条件均为可选，仅当对应参数有值时才追加到 QueryWrapper。
     *
     * @param currentPageNum 当前页码，为空或小于 1 时默认第 1 页
     * @param pageLimit      每页条数，为空或小于 1 时默认 {@link #DEFAULT_PAGE_LIMIT}
     * @param authorId       作者 id，对应 author_id
     * @param categoryMain   主分类 id，对应 category_main(关联 category.category_id)
     * @param categorySub    子分类 id，对应 category_sub(关联 category.category_id)
     * @param tagIds         标签 id 列表，命中任意一个即匹配(OR)，对应以逗号拼接的 tags(关联 tag.tag_id)
     * @param durationMin    视频时长下限(含)，对应 video_time_duration
     * @param durationMax    视频时长上限(含)，对应 video_time_duration
     * @param publishStart   发布日期下限(含)，对应 gmt_push
     * @param publishEnd     发布日期上限(含)，对应 gmt_push
     * @return 满足条件的视频分页结果，按 gmt_push 倒序
     */
    public IPage<Video> getVideoPageByConditions(Long currentPageNum, Long pageLimit,
                                                 String authorId,
                                                 String categoryMain, String categorySub,
                                                 List<String> tagIds,
                                                 Long durationMin, Long durationMax,
                                                 Date publishStart, Date publishEnd) {
        long current = (currentPageNum != null && currentPageNum > 0) ? currentPageNum : DEFAULT_CURRENT_PAGE;
        long size = (pageLimit != null && pageLimit > 0) ? pageLimit : DEFAULT_PAGE_LIMIT;
        Page<Video> page = new Page<>(current, size);

        QueryWrapper<Video> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(StringUtils.isNotEmpty(authorId), "author_id", authorId)
                .eq(StringUtils.isNotEmpty(categoryMain), "category_main", categoryMain)
                .eq(StringUtils.isNotEmpty(categorySub), "category_sub", categorySub)
                .ge(durationMin != null, "video_time_duration", durationMin)
                .le(durationMax != null, "video_time_duration", durationMax)
                .ge(publishStart != null, "gmt_push", publishStart)
                .le(publishEnd != null, "gmt_push", publishEnd);

        // tags 列为以逗号拼接的 tag_id 串，命中任意一个标签即匹配(OR)
        List<String> validTagIds = new ArrayList<>();
        if (CollectionUtils.isNotEmpty(tagIds)) {
            for (String tagId : tagIds) {
                if (StringUtils.isNotEmpty(tagId)) {
                    validTagIds.add(tagId);
                }
            }
        }
        if (CollectionUtils.isNotEmpty(validTagIds)) {
            queryWrapper.and(wrapper -> {
                for (int i = 0; i < validTagIds.size(); i++) {
                    if (i == 0) {
                        wrapper.apply("FIND_IN_SET({0}, tags)", validTagIds.get(i));
                    } else {
                        wrapper.or().apply("FIND_IN_SET({0}, tags)", validTagIds.get(i));
                    }
                }
            });
        }

        queryWrapper.orderByDesc("gmt_push");

        log.info("getVideoPageByConditions current:{} size:{} authorId:{} categoryMain:{} categorySub:{} tagIds:{} durationMin:{} durationMax:{} publishStart:{} publishEnd:{}",
                current, size, authorId, categoryMain, categorySub, validTagIds, durationMin, durationMax, publishStart, publishEnd);

        return page(page, queryWrapper);
    }
}

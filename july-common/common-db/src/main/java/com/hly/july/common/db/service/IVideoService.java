package com.hly.july.common.db.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.hly.july.common.db.dto.VideoFilterVO;
import com.hly.july.common.db.entity.Video;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Linyuan Hou
 * @since 2021-07-16
 */
public interface IVideoService extends IService<Video> {

    /**
     * 多条件筛选分页查询视频
     * 支持按分类(category_main/sub)、标签(tags)、作者(author_id)、
     * 视频时长范围、发布日期范围组合过滤
     *
     * @param filterVO 筛选条件
     * @return 分页结果
     */
    IPage<Video> getVideoPageByFilter(VideoFilterVO filterVO);

}

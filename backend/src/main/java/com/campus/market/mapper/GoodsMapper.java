package com.campus.market.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.market.entity.Goods;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * MyBatis Plus mapper for goods listings.
 */
public interface GoodsMapper extends BaseMapper<Goods> {

    @Select("SELECT * FROM goods WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    Goods selectByIdForUpdate(@Param("id") Long id);

    /**
     * Atomically increments views to avoid lost updates under concurrency.
     */
    @Update("UPDATE goods SET view_count = view_count + 1, update_time = update_time " +
            "WHERE id = #{id} AND status = 'ON_SALE' AND deleted = 0")
    int incrementViewCount(@Param("id") Long id);

    /**
     * Reserves an available listing. Exactly one concurrent buyer can succeed.
     */
    @Update("UPDATE goods SET status = 'RESERVED', update_time = CURRENT_TIMESTAMP " +
            "WHERE id = #{id} AND status = 'ON_SALE' AND deleted = 0")
    int reserveForOrder(@Param("id") Long id);

    @Update("UPDATE goods SET status = 'ON_SALE', update_time = CURRENT_TIMESTAMP " +
            "WHERE id = #{id} AND status = 'RESERVED' AND deleted = 0")
    int releaseFromOrder(@Param("id") Long id);

    @Update("UPDATE goods SET status = 'SOLD', update_time = CURRENT_TIMESTAMP " +
            "WHERE id = #{id} AND status = 'RESERVED' AND deleted = 0")
    int markAsSold(@Param("id") Long id);
}

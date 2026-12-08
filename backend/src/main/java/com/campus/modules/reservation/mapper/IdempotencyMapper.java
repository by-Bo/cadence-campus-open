package com.campus.modules.reservation.mapper;

import com.campus.modules.reservation.model.IdempotencyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IdempotencyMapper {
    IdempotencyRecord findByKey(@Param("accountId") String accountId,
                                @Param("bizType") String bizType,
                                @Param("idemKey") String idemKey);

    int insert(@Param("id") String id,
               @Param("accountId") String accountId,
               @Param("bizType") String bizType,
               @Param("idemKey") String idemKey,
               @Param("payloadHash") String payloadHash);

    int finish(@Param("id") String id,
               @Param("resultSnapshot") String resultSnapshot,
               @Param("actorId") String actorId);
}
